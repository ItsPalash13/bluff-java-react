import type { ThemeChrome } from '../types'

/** Classic cream-paper chrome — soft radius, MUI defaults under the hood. */
export function classicChrome(): ThemeChrome {
  return {
    radius: 8,
    /** MUI sx radius units (matches prior `borderRadius: 3`). */
    dialogRadius: 3,
    kickRadius: '50%',
    linkColor: 'primary.main',
    iconColor: 'text.secondary',
    sectionBorderColor: 'divider',
    insetBg: '#fffdf8',
    insetBorderColor: 'divider',
    insetBorderWidth: 1,
    panelBase: {
      p: 3.5,
      display: 'grid',
      gap: 1.75,
      borderRadius: 2,
      boxShadow: '0 18px 40px rgb(0 0 0 / 25%)',
      bgcolor: 'background.paper',
      color: 'text.primary',
    },
    panelDeep: {},
    feedBase: {
      display: 'grid',
      gridTemplateRows: 'auto minmax(0, 1fr) auto',
      gap: 1.25,
      p: 2,
      minHeight: { xs: 280, md: 420 },
      height: '100%',
      bgcolor: 'background.paper',
      borderRadius: 2,
      boxShadow: '0 18px 40px rgb(0 0 0 / 25%)',
    },
    feedDeep: {},
    selectSx: { bgcolor: '#fffdf8' },
    menuPaperSx: null,
    composeExtraSx: {
      borderRadius: 2,
      boxShadow: '0 12px 28px rgb(0 0 0 / 30%)',
    },
    popoverExtraSx: {},
    containedButtonSx: null,
    avatar: {
      selectedBorder: 'primary.main',
      idleBorder: 'divider',
      bgcolor: '#fffdf8',
      radius: 1,
      labelColor: null,
      selectedGlow: '#1f6b4a44',
    },
  }
}
