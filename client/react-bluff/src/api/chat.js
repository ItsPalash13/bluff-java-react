import { api } from './http'

/**
 * HTTP alternate adapter (educational). The UI sends chat over STOMP instead;
 * see roomSocket.sendChat → /app/rooms/{code}/chat.
 */
export function postChatMessage(roomCode, text) {
  return api(`/api/rooms/${encodeURIComponent(roomCode)}/chat`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ text }),
  })
}
