import type { SxProps, Theme } from '@mui/material/styles'
import type { GameTheme, ThemeSurface } from './types'

export function themeSurfaceUrl(theme: GameTheme, surface: ThemeSurface): string {
  switch (surface) {
    case 'home':
      return theme.homeBackgroundUrl
    case 'room':
      return theme.roomBackgroundUrl
    case 'game':
      return theme.gameBackgroundUrl
  }
}

/** Full-viewport page shell background for home / room / game. */
export function themeSurfaceSx(theme: GameTheme, surface: ThemeSurface): SxProps<Theme> {
  const image = themeSurfaceUrl(theme, surface)
  return {
    minHeight: 'var(--app-height, 100dvh)',
    backgroundColor: theme.ambient,
    backgroundImage: image ? `url(${image})` : 'none',
    backgroundSize: 'cover',
    backgroundPosition: 'center',
    backgroundRepeat: 'no-repeat',
    // `fixed` breaks under the phone 90° `.app-orient` rotate
    backgroundAttachment: 'scroll',
  }
}
