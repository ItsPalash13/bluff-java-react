import { Client, type StompSubscription } from '@stomp/stompjs'
import { wsUrl } from '../config'
import type { RoomEvent, RoomMember, SocketStatus } from '../types'

/** Give up after this many reconnect starts inside {@link RECONNECT_WINDOW_MS}. */
export const MAX_ROOM_RECONNECTS_IN_WINDOW = 3
/** Sliding window for reconnect flapping detection. */
export const RECONNECT_WINDOW_MS = 5000
/** Absolute ceiling across a long outage (resets only when the socket is closed). */
export const MAX_ROOM_RECONNECT_ATTEMPTS = 10
/**
 * After the tab was hidden at least this long, force reconnect on wake even if
 * STOMP still reports connected (mobile freeze / zombie socket).
 * Under Spring's ~30s heartbeat silence so we recover inside room grace.
 */
export const VISIBILITY_FORCE_RECONNECT_MS = 20_000

export type RoomSocketHandle = {
  sendFeed: (text: string) => void
  close: () => void
}

/** Matches server `RoomSubscriptionInterceptor` STOMP ERROR `bluff-reason` values. */
export type RoomAccessDenial =
  | 'ROOM_GONE'
  | 'NOT_MEMBER'
  | 'INVALID_TOPIC'

type SubscribeOptions = {
  onEvent?: (event: RoomEvent) => void
  onStatus?: (status: SocketStatus) => void
  onSubscribed?: () => void
  onFatal?: (reason: string) => void
  /** Room missing / not a member — do not reconnect; leave the table. */
  onRoomDenied?: (reason: RoomAccessDenial, message: string) => void
}

function readStompReason(frame: { headers?: Record<string, string> } | undefined): string {
  const headers = frame?.headers || {}
  return (
    headers['bluff-reason'] ||
    headers['bluff_reason'] ||
    headers.message ||
    ''
  ).trim()
}

function classifyRoomDenial(
  frame: { headers?: Record<string, string>; body?: string } | undefined,
): { code: RoomAccessDenial; message: string } | null {
  const headers = frame?.headers || {}
  const code = (headers['bluff-reason'] || headers['bluff_reason'] || '').trim().toUpperCase()
  const message = (headers.message || frame?.body || '').trim()
  if (code === 'ROOM_GONE' || code === 'NOT_MEMBER' || code === 'INVALID_TOPIC') {
    return {
      code,
      message:
        message ||
        (code === 'ROOM_GONE'
          ? 'No room found with that code. Check the code and try again.'
          : code === 'NOT_MEMBER'
            ? 'Not a member of this room'
            : 'Invalid room topic'),
    }
  }
  const blob = `${code} ${message} ${readStompReason(frame)}`.toLowerCase()
  if (
    blob.includes('no room found') ||
    blob.includes('room not found') ||
    blob.includes('room_gone')
  ) {
    return {
      code: 'ROOM_GONE',
      message: message || 'No room found with that code. Check the code and try again.',
    }
  }
  if (blob.includes('not a member')) {
    return { code: 'NOT_MEMBER', message: message || 'Not a member of this room' }
  }
  return null
}

/**
 * Subscribe to room realtime events with reconnect + exponential backoff.
 *
 * Important: after an unexpected WebSocket drop, @stomp/stompjs keeps `client.active === true`
 * when `reconnectDelay` is 0. Calling `activate()` again is a no-op ("Already active"),
 * so the UI stuck on "reconnecting" forever. We must `deactivate` then `activate`.
 */
export function subscribeToRoom(
  roomCode: string,
  { onEvent, onStatus, onSubscribed, onFatal, onRoomDenied }: SubscribeOptions,
): RoomSocketHandle {
  const code = (roomCode || '').toLowerCase()
  let closed = false
  let subscription: StompSubscription | null = null
  let attempt = 0
  let timer: ReturnType<typeof setTimeout> | null = null
  let reconnecting = false
  let fatalReported = false
  let reconnectStarts: number[] = []
  /** When the document last became hidden; used for wake-up zombie detection. */
  let hiddenAt: number | null = null

  const client = new Client({
    brokerURL: wsUrl,
    reconnectDelay: 0,
    heartbeatIncoming: 10000,
    heartbeatOutgoing: 10000,
    debug: (msg) => {
      if (import.meta.env.DEV) {
        console.debug('[stomp]', msg)
      }
    },
    onConnect: () => {
      if (closed) {
        return
      }
      attempt = 0
      reconnecting = false
      onStatus?.('connected')
      try {
        subscription?.unsubscribe()
      } catch {
        // ignore
      }
      subscription = client.subscribe(`/topic/rooms/${code}`, (message) => {
        if (closed) {
          return
        }
        try {
          const body = JSON.parse(message.body) as RoomEvent
          onEvent?.(body)
        } catch {
          // ignore malformed payloads
        }
      })
      onSubscribed?.()
    },
    onDisconnect: () => {
      if (!closed) {
        onStatus?.('disconnected')
      }
    },
    onStompError: (frame) => {
      const denial = classifyRoomDenial(frame)
      console.warn(
        '[stomp] error',
        denial?.code || frame?.headers?.['bluff-reason'],
        frame?.headers?.message || frame?.body || frame,
      )
      onStatus?.('error')
      if (denial) {
        denyRoom(denial.code, denial.message)
      }
    },
    onWebSocketClose: (evt) => {
      console.debug('[stomp] websocket closed', evt?.code, evt?.reason)
      if (closed) {
        return
      }
      onStatus?.('disconnected')
      scheduleReconnect()
    },
    onWebSocketError: (evt) => {
      console.warn('[stomp] websocket error', evt)
    },
  })

  function clearTimer() {
    if (timer) {
      clearTimeout(timer)
      timer = null
    }
  }

  function shutDownSocket() {
    clearTimer()
    if (typeof document !== 'undefined') {
      document.removeEventListener('visibilitychange', onVisibilityChange)
    }
    try {
      subscription?.unsubscribe()
    } catch {
      // ignore
    }
    subscription = null
    void client.deactivate({ force: true })
  }

  function denyRoom(code: RoomAccessDenial, message: string) {
    if (closed || fatalReported) {
      return
    }
    fatalReported = true
    closed = true
    onStatus?.('failed')
    onRoomDenied?.(code, message)
    shutDownSocket()
  }

  function giveUp(reason: string) {
    if (closed || fatalReported) {
      return
    }
    fatalReported = true
    closed = true
    onStatus?.('failed')
    onFatal?.(reason)
    shutDownSocket()
  }

  function tooManyReconnectsInWindow() {
    const now = Date.now()
    reconnectStarts = reconnectStarts.filter((t) => now - t <= RECONNECT_WINDOW_MS)
    reconnectStarts.push(now)
    return reconnectStarts.length > MAX_ROOM_RECONNECTS_IN_WINDOW
  }

  function scheduleReconnect() {
    if (closed || timer || reconnecting) {
      return
    }
    if (tooManyReconnectsInWindow()) {
      giveUp(
        `Lost connection after more than ${MAX_ROOM_RECONNECTS_IN_WINDOW} reconnects in ${RECONNECT_WINDOW_MS / 1000}s`,
      )
      return
    }
    attempt += 1
    if (attempt > MAX_ROOM_RECONNECT_ATTEMPTS) {
      giveUp(`Lost connection after ${MAX_ROOM_RECONNECT_ATTEMPTS} reconnect attempts`)
      return
    }
    const delay = Math.min(1000 * 2 ** (attempt - 1), 15000)
    const jitter = Math.floor(Math.random() * 400)
    onStatus?.('reconnecting')
    timer = setTimeout(() => {
      timer = null
      void reconnect()
    }, delay + jitter)
  }

  async function reconnect() {
    if (closed || reconnecting) {
      return
    }
    reconnecting = true
    onStatus?.('reconnecting')
    try {
      await client.deactivate({ force: true })
      if (!closed) {
        client.activate()
      }
    } catch (err) {
      console.warn('[stomp] reconnect failed', err)
      scheduleReconnect()
    } finally {
      reconnecting = false
    }
  }

  /**
   * Mobile tabs often freeze without firing WebSocket close. On wake: force a
   * reconnect if the socket looks dead or the tab was hidden long enough to be
   * a zombie; otherwise HTTP-resync via onSubscribed.
   */
  function onVisibilityChange() {
    if (typeof document === 'undefined') {
      return
    }
    if (document.visibilityState === 'hidden') {
      hiddenAt = Date.now()
      return
    }
    if (document.visibilityState !== 'visible' || closed || fatalReported) {
      return
    }
    const awayMs = hiddenAt != null ? Date.now() - hiddenAt : 0
    hiddenAt = null
    const doubtful = !client.connected || awayMs >= VISIBILITY_FORCE_RECONNECT_MS
    if (doubtful) {
      console.debug('[stomp] visibility resume — reconnect', {
        connected: client.connected,
        awayMs,
      })
      clearTimer()
      attempt = 0
      void reconnect()
      return
    }
    onSubscribed?.()
  }

  if (typeof document !== 'undefined') {
    document.addEventListener('visibilitychange', onVisibilityChange)
  }

  client.activate()

  return {
    sendFeed(text: string) {
      if (closed || !client.connected) {
        throw new Error('Not connected')
      }
      client.publish({
        destination: `/app/rooms/${code}/feed`,
        body: JSON.stringify({ text }),
        headers: { 'content-type': 'application/json' },
      })
    },
    close() {
      closed = true
      clearTimer()
      if (typeof document !== 'undefined') {
        document.removeEventListener('visibilitychange', onVisibilityChange)
      }
      try {
        subscription?.unsubscribe()
      } catch {
        // ignore
      }
      subscription = null
      void client.deactivate({ force: true })
    },
  }
}

export function memberLabel(member: RoomMember | null | undefined): string {
  if (!member) {
    return 'Someone'
  }
  if (member.displayName && member.displayName.trim()) {
    return member.displayName.trim()
  }
  const shortId =
    typeof member.actorId === 'string' ? member.actorId.slice(0, 8) : member.actorId
  return `${member.actorType}:${shortId || member.actorId}`
}
