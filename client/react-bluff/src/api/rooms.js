import { api } from './http'

export function listRooms() {
  return api('/api/rooms')
}

export function getRoom(roomCode) {
  return api(`/api/rooms/${encodeURIComponent(roomCode)}`)
}

export function createRoom(displayName) {
  return api('/api/rooms', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ displayName: displayName || undefined }),
  })
}

export function joinRoom(roomCode, displayName) {
  return api(`/api/rooms/${encodeURIComponent(roomCode)}/join`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ displayName: displayName || undefined }),
  })
}

export function spectateRoom(roomCode, displayName) {
  return api(`/api/rooms/${encodeURIComponent(roomCode)}/spectate`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ displayName: displayName || undefined }),
  })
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
