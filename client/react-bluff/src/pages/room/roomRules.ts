import type { RoomMember } from '../../types'

export const MIN_PLAYERS = 2
export const MIN_CARDS_PER_PLAYER = 7
/** Hand sizes in the lobby dropdown (13, 26, … up to floor(52 / players)). */
export const CARDS_PER_PLAYER_STEP = 13
export const DECK_SIZE = 52

export function seatedMembers(members: RoomMember[]) {
  return members.filter((member) => member.role !== 'SPECTATOR')
}

export function seatTag(member: RoomMember) {
  if (member.role === 'SPECTATOR') return 'watching'
  if (member.role === 'ROOM_ADMIN' || member.role === 'ADMIN') return 'host'
  return 'player'
}

export function maxCardsPerPlayer(playerCount: number) {
  return Math.floor(DECK_SIZE / playerCount)
}

/**
 * Hand sizes: always 7, multiples of 13 that fit, and floor(52 / players).
 * e.g. 3 players → 7, 13, 17.
 */
export function handSizeOptions(playerCount: number) {
  const count = Math.min(Math.max(playerCount, MIN_PLAYERS), 4)
  const max = maxCardsPerPlayer(count)
  const sizes = new Set<number>()
  if (MIN_CARDS_PER_PLAYER <= max) {
    sizes.add(MIN_CARDS_PER_PLAYER)
  }
  for (let size = CARDS_PER_PLAYER_STEP; size <= max; size += CARDS_PER_PLAYER_STEP) {
    sizes.add(size)
  }
  sizes.add(max)
  return [...sizes].sort((a, b) => a - b)
}
