import { Client } from '@stomp/stompjs'
import { wsUrl } from '../config'

/** Give up after this many reconnect starts inside {@link RECONNECT_WINDOW_MS}. */
export const MAX_ROOM_RECONNECTS_IN_WINDOW = 3
/** Sliding window for reconnect flapping detection. */
export const RECONNECT_WINDOW_MS = 5000
/** Absolute ceiling across a long outage (resets only when the socket is closed). */
export const MAX_ROOM_RECONNECT_ATTEMPTS = 10

/**
 * Subscribe to room realtime events with reconnect + exponential backoff.
 *
 * Important: after an unexpected WebSocket drop, @stomp/stompjs keeps `client.active === true`
 * when `reconnectDelay` is 0. Calling `activate()` again is a no-op ("Already active"),
 * so the UI stuck on "reconnecting" forever. We must `deactivate` then `activate`.
 *
 * Flapping: more than {@link MAX_ROOM_RECONNECTS_IN_WINDOW} reconnect starts within
 * {@link RECONNECT_WINDOW_MS} → fatal (UI leaves the room / join gate).
 *
 * @returns {{ close: () => void }}
 */
export function subscribeToRoom(roomCode, { onEvent, onStatus, onSubscribed, onFatal }) {
	const code = (roomCode || '').toUpperCase()
	let closed = false
	let subscription = null
	let attempt = 0
	let timer = null
	let reconnecting = false
	let fatalReported = false
	/** @type {number[]} timestamps of reconnect starts (ms) */
	let reconnectStarts = []

	const client = new Client({
		brokerURL: wsUrl,
		// Custom reconnect below — built-in must stay off or it races with our deactivate/activate.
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
					const body = JSON.parse(message.body)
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
			console.warn('[stomp] error', frame?.headers?.message || frame?.body || frame)
			onStatus?.('error')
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

	function giveUp(reason) {
		if (closed || fatalReported) {
			return
		}
		fatalReported = true
		closed = true
		clearTimer()
		onStatus?.('failed')
		onFatal?.(reason)
		try {
			subscription?.unsubscribe()
		} catch {
			// ignore
		}
		subscription = null
		void client.deactivate({ force: true })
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

	/**
	 * deactivate → activate is required. activate() alone does nothing while active=true.
	 */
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

	client.activate()

	return {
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
			clearTimer()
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

export function memberLabel(member) {
	if (!member) {
		return 'Someone'
	}
	if (member.displayName && member.displayName.trim()) {
		return member.displayName.trim()
	}
	return `${member.actorType}:${member.actorId?.slice?.(0, 8) || member.actorId}`
}
