import type { SxProps, Theme } from '@mui/material/styles'
import type { GameTheme, ThemeSurface } from './types'

function mergeSx(...parts: Array<SxProps<Theme> | null | undefined>): SxProps<Theme> {
  return Object.assign({}, ...parts.map((part) => part || {}))
}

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

/** Lobby / room / auth cards — token-driven boards vs cream papers. */
export function themePanelSx(
  theme: GameTheme,
  options: { wide?: boolean } = {},
): SxProps<Theme> {
  const width = options.wide ? 'min(100%, 560px)' : 'min(100%, 400px)'
  return mergeSx(theme.chrome.panelBase, theme.chrome.panelDeep, { width })
}

export function themeSectionSx(theme: GameTheme): SxProps<Theme> {
  return {
    display: 'grid',
    gap: 1.5,
    pt: 1,
    borderTop: 1,
    borderColor: theme.chrome.sectionBorderColor,
  }
}

export function themeInsetSx(theme: GameTheme): SxProps<Theme> {
  return {
    display: 'flex',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 1.5,
    p: 1.25,
    bgcolor: theme.chrome.insetBg,
    border: theme.chrome.insetBorderWidth,
    borderColor: theme.chrome.insetBorderColor,
    borderRadius: theme.chrome.radius === 0 ? 0 : 1,
    color: theme.chrome.radius === 0 ? theme.text : undefined,
  }
}

export function themeFeedSx(theme: GameTheme): SxProps<Theme> {
  return mergeSx(theme.chrome.feedBase, theme.chrome.feedDeep)
}

export function themeSelectSx(theme: GameTheme): SxProps<Theme> {
  return theme.chrome.selectSx
}

export function themeMenuPaperSx(theme: GameTheme): SxProps<Theme> | null {
  return theme.chrome.menuPaperSx
}

export function themeComposePaperSx(theme: GameTheme): SxProps<Theme> {
  return mergeSx(
    {
      display: 'grid',
      gridTemplateColumns: '1fr auto',
      gap: 1,
      alignItems: 'center',
      width: 'min(320px, calc(100% - 24px))',
      p: 1.25,
    },
    theme.chrome.composeExtraSx,
  )
}

export function themePopoverSx(theme: GameTheme): SxProps<Theme> {
  return mergeSx(
    {
      position: 'absolute',
      top: 'calc(100% + 6px)',
      right: 0,
      p: 1.5,
      maxWidth: 280,
      width: 'max-content',
    },
    theme.chrome.popoverExtraSx,
  )
}

export function themeContainedButtonSx(theme: GameTheme): SxProps<Theme> | null {
  return theme.chrome.containedButtonSx
}

export function themeLinkColor(theme: GameTheme): string {
  return theme.chrome.linkColor
}

export function themeIconColor(theme: GameTheme): string {
  return theme.chrome.iconColor
}
