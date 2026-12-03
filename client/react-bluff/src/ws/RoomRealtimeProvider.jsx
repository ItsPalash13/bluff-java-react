import { useEffect, useRef, useState } from 'react'
import * as roomsApi from '../api/rooms'
import { RoomRealtimeContext } from './roomRealtimeContext'
import { subscribeToRoom } from './roomSocket'

/**
 * Owns the room WebSocket. Mount only while the user is inside a joined room
 * (not on lobby / join gate).
 */
export default function RoomRealtimeProvider({ roomCode, onEvent, onRoomSync, children }) {
  const [status, setStatus] = useState('idle')
  const onEventRef = useRef(onEvent)
  const onRoomSyncRef = useRef(onRoomSync)

  useEffect(() => {
    onEventRef.current = onEvent
  }, [onEvent])

  useEffect(() => {
    onRoomSyncRef.current = onRoomSync
  }, [onRoomSync])

  useEffect(() => {
    const code = (roomCode || '').toUpperCase()
    if (!code) {
      setStatus('idle')
      return undefined
    }

    let active = true
    setStatus('connecting')
    const handle = subscribeToRoom(code, {
      onEvent: (event) => onEventRef.current?.(event),
      onStatus: (next) => {
        if (active) {
          setStatus(next)
        }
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

    return () => {
      active = false
      handle.close()
      setStatus('idle')
    }
  }, [roomCode])

  return (
    <RoomRealtimeContext.Provider value={{ status, roomCode: (roomCode || '').toUpperCase() }}>
      {children}
    </RoomRealtimeContext.Provider>
  )
}
