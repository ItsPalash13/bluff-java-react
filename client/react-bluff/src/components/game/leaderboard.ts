import type { Game } from '../../types'

export type LeaderboardEntry = {
  key: string
  place: number
  label: string
  avatarImageId?: string | null
}

function actorKey(type: string, id: string) {
  return `${type}:${id}`
}

export function podiumRankLabel(place: number) {
  if (place === 1) return '1st'
  if (place === 2) return '2nd'
  if (place === 3) return '3rd'
  return `${place}th`
}

export function buildLeaderboard(game: Game): LeaderboardEntry[] {
  const players = Array.isArray(game.players) ? game.players : []
  const byKey = new Map(
    players.map((player) => [actorKey(player.actorType, player.actorId), player] as const),
  )
  const seen = new Set<string>()
  const ranked: LeaderboardEntry[] = []

  for (const winner of game.winners || []) {
    const key = actorKey(winner.actorType, winner.actorId)
    if (seen.has(key)) {
      continue
    }
    seen.add(key)
    const player = byKey.get(key)
    ranked.push({
      key,
      place: ranked.length + 1,
      label: player?.displayName || key,
      avatarImageId: player?.avatarImageId,
    })
  }

  for (const player of players) {
    const key = actorKey(player.actorType, player.actorId)
    if (seen.has(key)) {
      continue
    }
    seen.add(key)
    ranked.push({
      key,
      place: ranked.length + 1,
      label: player.displayName || key,
      avatarImageId: player.avatarImageId,
    })
  }

  return ranked
}
