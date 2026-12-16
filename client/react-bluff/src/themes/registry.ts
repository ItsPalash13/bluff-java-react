import classic from './classic'
import pixelArt from './pixelArt'
import type { GameTheme, GameThemeId } from './types'

const themes: Record<GameThemeId, GameTheme> = {
  'pixel-art': pixelArt,
  classic,
}

export const DEFAULT_GAME_THEME: GameThemeId = 'pixel-art'

export function isGameThemeId(value: string): value is GameThemeId {
  return Object.prototype.hasOwnProperty.call(themes, value)
}

export function listGameThemes(): GameTheme[] {
  return Object.values(themes)
}

export function getGameTheme(id: GameThemeId = DEFAULT_GAME_THEME): GameTheme {
  return themes[id] ?? themes[DEFAULT_GAME_THEME]
}

export const DEFAULT_AVATAR_ID = getGameTheme(DEFAULT_GAME_THEME).defaultAvatarId

export function avatarUrl(avatarImageId: string | null | undefined): string | null {
  if (!avatarImageId) {
    return null
  }
  for (const theme of listGameThemes()) {
    const match = theme.avatars.find((avatar) => avatar.id === avatarImageId)
    if (match) {
      return `${theme.avatarsRoot}/${match.file}`
    }
  }
  return null
}

export function isAvatarImageId(value: string): boolean {
  return listGameThemes().some((theme) => theme.avatars.some((avatar) => avatar.id === value))
}
