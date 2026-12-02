import { api } from './http'

export function listRooms() {
  return api('/api/rooms')
}

export function createRoom() {
  return api('/api/rooms', { method: 'POST' })
}

export function joinRoom(roomCode) {
  return api(`/api/rooms/${encodeURIComponent(roomCode)}/join`, { method: 'POST' })
}

export function spectateRoom(roomCode) {
  return api(`/api/rooms/${encodeURIComponent(roomCode)}/spectate`, { method: 'POST' })
}

export function leaveRoom(roomCode) {
  return api(`/api/rooms/${encodeURIComponent(roomCode)}/leave`, { method: 'POST' })
}

export function lockRoom(roomCode) {
  return api(`/api/rooms/${encodeURIComponent(roomCode)}/lock`, { method: 'POST' })
}

export function unlockRoom(roomCode) {
  return api(`/api/rooms/${encodeURIComponent(roomCode)}/unlock`, { method: 'POST' })
}

export function removePlayer(roomCode, { actorType, actorId }) {
  return api(`/api/rooms/${encodeURIComponent(roomCode)}/remove-player`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ actorType, actorId }),
  })
}

export function deleteRoom(roomCode) {
  return api(`/api/rooms/${encodeURIComponent(roomCode)}`, { method: 'DELETE' })
}
