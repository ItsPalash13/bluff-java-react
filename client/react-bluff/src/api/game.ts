import type { GamePayload, PlayingCard } from '../types'
import { api } from './http'

export function startGame(roomCode: string, cardsPerPlayer: number) {
  return api<GamePayload>(`/api/rooms/${encodeURIComponent(roomCode)}/game/start`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ cardsPerPlayer }),
  })
}

export function getGame(roomCode: string) {
  return api<GamePayload>(`/api/rooms/${encodeURIComponent(roomCode)}/game`)
}

export function playCards(roomCode: string, cards: PlayingCard[], declaredRank?: string) {
  return api<GamePayload>(`/api/rooms/${encodeURIComponent(roomCode)}/game/play`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      cards,
      declaredRank: declaredRank || undefined,
    }),
  })
}

export function passTurn(roomCode: string) {
  return api<GamePayload>(`/api/rooms/${encodeURIComponent(roomCode)}/game/pass`, {
    method: 'POST',
  })
}

export function challenge(roomCode: string) {
  return api<GamePayload>(`/api/rooms/${encodeURIComponent(roomCode)}/game/challenge`, {
    method: 'POST',
  })
}
