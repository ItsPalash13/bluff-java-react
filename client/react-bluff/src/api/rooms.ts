import type { ActorRef, Room } from '../types'
import { api } from './http'

export function listRooms() {
  return api<Room[]>('/api/rooms')
}

export function getRoom(roomCode: string) {
  return api<Room>(`/api/rooms/${encodeURIComponent(roomCode)}`)
}

export function createRoom(displayName?: string | null) {
  return api<Room>('/api/rooms', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ displayName: displayName || undefined }),
  })
}

export function joinRoom(roomCode: string, displayName?: string | null) {
  return api<Room>(`/api/rooms/${encodeURIComponent(roomCode)}/join`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ displayName: displayName || undefined }),
  })
}

export function spectateRoom(roomCode: string, displayName?: string | null) {
  return api<Room>(`/api/rooms/${encodeURIComponent(roomCode)}/spectate`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ displayName: displayName || undefined }),
  })
}

export function leaveRoom(roomCode: string) {
  return api(`/api/rooms/${encodeURIComponent(roomCode)}/leave`, { method: 'POST' })
}

export function lockRoom(roomCode: string) {
  return api<Room>(`/api/rooms/${encodeURIComponent(roomCode)}/lock`, { method: 'POST' })
}

export function unlockRoom(roomCode: string) {
  return api<Room>(`/api/rooms/${encodeURIComponent(roomCode)}/unlock`, { method: 'POST' })
}

export function removePlayer(roomCode: string, { actorType, actorId }: ActorRef) {
  return api(`/api/rooms/${encodeURIComponent(roomCode)}/remove-player`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ actorType, actorId }),
  })
}

export function deleteRoom(roomCode: string) {
  return api(`/api/rooms/${encodeURIComponent(roomCode)}`, { method: 'DELETE' })
}
