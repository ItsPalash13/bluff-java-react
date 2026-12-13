import { createContext, useContext } from 'react'
import type { SocketStatus } from '../types'

export type RoomRealtimeContextValue = {
  status: SocketStatus
  fatal: string | null
  roomCode: string
  sendFeedItem: (text: string) => void
}

export const RoomRealtimeContext = createContext<RoomRealtimeContextValue | null>(null)

export function useRoomRealtime() {
  const value = useContext(RoomRealtimeContext)
  if (!value) {
    throw new Error('useRoomRealtime must be used inside RoomRealtimeProvider')
  }
  return value
}
