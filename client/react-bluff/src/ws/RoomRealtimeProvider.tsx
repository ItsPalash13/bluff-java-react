import { useEffect, useRef, useState, type ReactNode } from 'react'
import { ApiError } from '../api/http'
import * as roomsApi from '../api/rooms'
import type { Room, RoomEvent, SocketStatus } from '../types'
import { RoomRealtimeContext } from './roomRealtimeContext'
import {
  subscribeToRoom,
  type RoomAccessDenial,
  type RoomSocketHandle,
} from './roomSocket'

type Props = {
  roomCode: string
  onEvent?: (event: RoomEvent) => void
  onRoomSync?: (room: Room) => void
  onReconnectFailed?: (reason: string) => void
  /** Room missing / membership lost — leave table, do not flap reconnect. */
  onRoomDenied?: (code: RoomAccessDenial, message: string) => void
  children: ReactNode
}

/**
 * Owns the room WebSocket. Mount only while the user is inside a joined room
 * (not on lobby / join gate).
 */
export default function RoomRealtimeProvider({
  roomCode,
  onEvent,
  onRoomSync,
  onReconnectFailed,
  onRoomDenied,
  children,
}: Props) {
  const [status, setStatus] = useState<SocketStatus>('idle')
  const [fatal, setFatal] = useState<string | null>(null)
  const onEventRef = useRef(onEvent)
  const onRoomSyncRef = useRef(onRoomSync)
  const onReconnectFailedRef = useRef(onReconnectFailed)
  const onRoomDeniedRef = useRef(onRoomDenied)
  const socketRef = useRef<RoomSocketHandle | null>(null)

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
    onRoomDeniedRef.current = onRoomDenied
  }, [onRoomDenied])

  useEffect(() => {
    const code = (roomCode || '').toLowerCase()
    if (!code) {
      setStatus('idle')
      setFatal(null)
      socketRef.current = null
      return undefined
    }

    let active = true
    setStatus('connecting')
    setFatal(null)

    function denyRoom(denial: RoomAccessDenial, message: string) {
      if (!active) {
        return
      }
      setFatal(message)
      setStatus('failed')
      onRoomDeniedRef.current?.(denial, message)
    }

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
      onRoomDenied: (denial, message) => {
        denyRoom(denial, message)
      },
      onSubscribed: () => {
        roomsApi
          .getRoom(code)
          .then((fresh) => {
            if (active) {
              onRoomSyncRef.current?.(fresh)
            }
          })
          .catch((err) => {
            if (!active) {
              return
            }
            if (err instanceof ApiError && err.status === 404) {
              handle.close()
              denyRoom(
                'ROOM_GONE',
                err.message || 'No room found with that code. Check the code and try again.',
              )
              return
            }
            if (err instanceof ApiError && err.status === 403) {
              handle.close()
              denyRoom('NOT_MEMBER', err.message || 'Not a member of this room')
            }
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

  function sendFeedItem(text: string) {
    const handle = socketRef.current
    if (!handle?.sendFeed) {
      throw new Error('Not connected')
    }
    handle.sendFeed(text)
  }

  return (
    <RoomRealtimeContext.Provider
      value={{
        status,
        fatal,
        roomCode: (roomCode || '').toLowerCase(),
        sendFeedItem,
      }}
    >
      {children}
    </RoomRealtimeContext.Provider>
  )
}
