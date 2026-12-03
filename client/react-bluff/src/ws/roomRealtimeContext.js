import { createContext, useContext } from 'react'

export const RoomRealtimeContext = createContext(null)

export function useRoomRealtime() {
  const value = useContext(RoomRealtimeContext)
  if (!value) {
    throw new Error('useRoomRealtime must be used inside RoomRealtimeProvider')
  }
  return value
}
