import { api } from './http'

/**
 * HTTP alternate adapter (educational). The UI sends feed over STOMP instead;
 * see roomSocket.sendFeed → /app/rooms/{code}/feed.
 */
export function postFeedItem(roomCode: string, text: string) {
  return api(`/api/rooms/${encodeURIComponent(roomCode)}/feed`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ text }),
  })
}
