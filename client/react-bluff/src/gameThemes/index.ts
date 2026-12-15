import classic from './classic'
import pixelArt from './pixelArt/index'
import type { GameTheme, GameThemeId, ThemeSurface } from './types'

export type { GameTheme, GameThemeId, ThemeSurface }
export { themeSurfaceSx, themeSurfaceUrl } from './surface'
export { themeFeedSx, themeInsetSx, themePanelSx, themeSectionSx } from './chrome'
export {
  PIXEL_AVATARS,
  DEFAULT_AVATAR_ID,
  avatarUrl,
  isAvatarImageId,
  type AvatarOption,
} from './pixelArt/index'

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
