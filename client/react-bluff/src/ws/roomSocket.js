import { Client } from '@stomp/stompjs'
import { wsUrl } from '../config'

/**
 * Subscribe to room realtime events with reconnect + exponential backoff.
 * @returns {{ close: () => void }}
 */
export function subscribeToRoom(roomCode, { onEvent, onStatus, onSubscribed }) {
  const code = (roomCode || '').toUpperCase()
  let closed = false
  let subscription = null

  const client = new Client({
    brokerURL: wsUrl,
    reconnectDelay: 0,
    heartbeatIncoming: 10000,
    heartbeatOutgoing: 10000,
    onConnect: () => {
      if (closed) {
        return
      }
      onStatus?.('connected')
      subscription = client.subscribe(`/topic/rooms/${code}`, (message) => {
        if (closed) {
          return
        }
        try {
          const body = JSON.parse(message.body)
          onEvent?.(body)
        } catch {
          // ignore malformed payloads
        }
      })
      onSubscribed?.()
    },
    onDisconnect: () => {
      onStatus?.('disconnected')
    },
    onStompError: () => {
      onStatus?.('error')
    },
    onWebSocketClose: () => {
      onStatus?.('disconnected')
      if (!closed) {
        scheduleReconnect()
      }
    },
  })

  let attempt = 0
  let timer = null

  function scheduleReconnect() {
    if (closed || timer) {
      return
    }
    const delay = Math.min(1000 * 2 ** attempt, 15000)
    const jitter = Math.floor(Math.random() * 400)
    attempt += 1
    onStatus?.('reconnecting')
    timer = setTimeout(() => {
      timer = null
      if (!closed) {
        client.activate()
      }
    }, delay + jitter)
  }

  client.activate()

  return {
    /**
     * Preferred chat path: STOMP SEND /app/rooms/{code}/chat.
     * HTTP POST /api/rooms/{code}/chat remains for the alternate adapter.
     */
    sendChat(text) {
      if (closed || !client.connected) {
        throw new Error('Not connected')
      }
      client.publish({
        destination: `/app/rooms/${code}/chat`,
        body: JSON.stringify({ text }),
        headers: { 'content-type': 'application/json' },
      })
    },
    close() {
      closed = true
      if (timer) {
        clearTimeout(timer)
        timer = null
      }
      try {
        subscription?.unsubscribe()
      } catch {
        // ignore
      }
      subscription = null
      // Force-drop the socket so React Strict Mode remounts don't leave extras open.
      void client.deactivate({ force: true })
    },
  }
}

export function memberLabel(member) {
  if (!member) {
    return 'Someone'
  }
  if (member.displayName && member.displayName.trim()) {
    return member.displayName.trim()
  }
  return `${member.actorType}:${member.actorId?.slice?.(0, 8) || member.actorId}`
}
