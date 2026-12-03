import { api } from './http'

export function postComment(roomCode, text) {
  return api(`/api/rooms/${encodeURIComponent(roomCode)}/comments`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ text }),
  })
}
