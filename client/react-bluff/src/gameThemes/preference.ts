import { DEFAULT_GAME_THEME, isGameThemeId, type GameThemeId } from './index'

export const GAME_THEME_COOKIE = 'bluff_game_theme'
const MAX_AGE_SECONDS = 60 * 60 * 24 * 365

function readCookie(name: string): string | null {
  if (typeof document === 'undefined') {
    return null
  }
  const prefix = `${encodeURIComponent(name)}=`
  for (const part of document.cookie.split(';')) {
    const trimmed = part.trim()
    if (trimmed.startsWith(prefix)) {
      return decodeURIComponent(trimmed.slice(prefix.length))
    }
  }
  return null
}

export function readGameThemePreference(): GameThemeId {
  const raw = readCookie(GAME_THEME_COOKIE)
  if (raw && isGameThemeId(raw)) {
    return raw
  }
  return DEFAULT_GAME_THEME
}

export function writeGameThemePreference(themeId: GameThemeId) {
  if (typeof document === 'undefined') {
    return
  }
  document.cookie = [
    `${encodeURIComponent(GAME_THEME_COOKIE)}=${encodeURIComponent(themeId)}`,
    'Path=/',
    `Max-Age=${MAX_AGE_SECONDS}`,
    'SameSite=Lax',
  ].join('; ')
}
