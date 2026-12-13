import { api } from './http'

export function startGame(roomCode, cardsPerPlayer) {
  return api(`/api/rooms/${encodeURIComponent(roomCode)}/game/start`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ cardsPerPlayer }),
  })
}

export function getGame(roomCode) {
  return api(`/api/rooms/${encodeURIComponent(roomCode)}/game`)
}

export function playCards(roomCode, cards, declaredRank) {
  return api(`/api/rooms/${encodeURIComponent(roomCode)}/game/play`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      cards,
      declaredRank: declaredRank || undefined,
    }),
  })
}

export function passTurn(roomCode) {
  return api(`/api/rooms/${encodeURIComponent(roomCode)}/game/pass`, {
    method: 'POST',
  })
}

export function challenge(roomCode) {
  return api(`/api/rooms/${encodeURIComponent(roomCode)}/game/challenge`, {
    method: 'POST',
  })
}
