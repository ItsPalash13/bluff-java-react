import { useEffect, useRef, useState } from 'react'
import * as roomsApi from '../api/rooms'
import { RoomRealtimeContext } from './roomRealtimeContext'
import { subscribeToRoom } from './roomSocket'

/**
 * Owns the room WebSocket. Mount only while the user is inside a joined room
 * (not on lobby / join gate).
 */
export default function RoomRealtimeProvider({
	roomCode,
	onEvent,
	onRoomSync,
	onReconnectFailed,
	children,
}) {
	const [status, setStatus] = useState('idle')
	const [fatal, setFatal] = useState(null)
	const onEventRef = useRef(onEvent)
	const onRoomSyncRef = useRef(onRoomSync)
	const onReconnectFailedRef = useRef(onReconnectFailed)
	const socketRef = useRef(null)

	useEffect(() => {
		onEventRef.current = onEvent
	}, [onEvent])

	useEffect(() => {
		onRoomSyncRef.current = onRoomSync
	}, [onRoomSync])

	useEffect(() => {
		onReconnectFailedRef.current = onReconnectFailed
	}, [onReconnectFailed])

	useEffect(() => {
		const code = (roomCode || '').toUpperCase()
		if (!code) {
			setStatus('idle')
			setFatal(null)
			socketRef.current = null
			return undefined
		}

		let active = true
		setStatus('connecting')
		setFatal(null)
		const handle = subscribeToRoom(code, {
			onEvent: (event) => onEventRef.current?.(event),
			onStatus: (next) => {
				if (active) {
					setStatus(next)
				}
			},
			onFatal: (reason) => {
				if (!active) {
					return
				}
				setFatal(reason)
				setStatus('failed')
				onReconnectFailedRef.current?.(reason)
			},
			onSubscribed: () => {
				roomsApi
					.getRoom(code)
					.then((fresh) => {
						if (active) {
							onRoomSyncRef.current?.(fresh)
						}
					})
					.catch(() => {
						// room may have closed during reconnect
					})
			},
		})
		socketRef.current = handle

		return () => {
			active = false
			socketRef.current = null
			handle.close()
			setStatus('idle')
		}
	}, [roomCode])

	function sendChatMessage(text) {
		const handle = socketRef.current
		if (!handle?.sendChat) {
			throw new Error('Not connected')
		}
		handle.sendChat(text)
	}

	return (
		<RoomRealtimeContext.Provider
			value={{
				status,
				fatal,
				roomCode: (roomCode || '').toUpperCase(),
				sendChatMessage,
			}}
		>
			{children}
		</RoomRealtimeContext.Provider>
	)
}
