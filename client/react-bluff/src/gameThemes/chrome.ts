import type { SxProps, Theme } from '@mui/material/styles'
import type { GameTheme } from './types'

const classicPaperBase = {
  p: 3.5,
  display: 'grid',
  gap: 1.75,
  borderRadius: 2,
  boxShadow: '0 18px 40px rgb(0 0 0 / 25%)',
  bgcolor: 'background.paper',
  color: 'text.primary',
} as const

/** Lobby / room / auth cards — pixel boards vs classic cream papers. */
export function themePanelSx(
  theme: GameTheme,
  options: { wide?: boolean } = {},
): SxProps<Theme> {
  const width = options.wide ? 'min(100%, 560px)' : 'min(100%, 400px)'

  if (theme.id !== 'pixel-art') {
    return {
      ...classicPaperBase,
      width,
    }
  }

  return {
    width,
    p: 3,
    display: 'grid',
    gap: 1.75,
    borderRadius: 0,
    bgcolor: '#241810',
    color: theme.text,
    border: `4px solid ${theme.accent}`,
    boxShadow: '6px 6px 0 rgb(0 0 0 / 85%)',
    backgroundImage: `linear-gradient(180deg, #3a261c 0%, #241810 55%, #1a120e 100%)`,
    '& .MuiTypography-overline': {
      color: theme.accent,
      letterSpacing: '0.16em',
      fontWeight: 800,
    },
    '& .MuiTypography-h1, & .MuiTypography-h6': {
      color: theme.text,
      fontFamily: 'Georgia, "Times New Roman", serif',
      textShadow: '2px 2px 0 rgb(0 0 0 / 55%)',
    },
    '& .MuiTypography-root': {
      color: theme.text,
    },
    '& .MuiTypography-colorTextSecondary, & .MuiTypography-body2': {
      color: `${theme.muted} !important`,
    },
    '& .MuiLink-root': {
      color: theme.accent,
      fontWeight: 800,
      textDecorationColor: theme.accent,
    },
    '& .MuiDivider-root, & [class*="MuiBox-root"]': {
      borderColor: 'rgb(232 184 74 / 35%)',
    },
    '& .MuiOutlinedInput-root': {
      bgcolor: '#1a1210',
      color: theme.text,
      borderRadius: 0,
      '& fieldset': {
        borderColor: 'rgb(232 184 74 / 55%)',
        borderWidth: 2,
      },
      '&:hover fieldset': {
        borderColor: theme.accent,
      },
      '&.Mui-focused fieldset': {
        borderColor: theme.accent,
        borderWidth: 2,
      },
    },
    '& .MuiInputBase-input, & .MuiSelect-select': {
      color: `${theme.text} !important`,
      WebkitTextFillColor: `${theme.text} !important`,
    },
    '& .Mui-disabled .MuiInputBase-input, & .Mui-disabled .MuiSelect-select': {
      color: 'rgb(246 239 228 / 55%) !important',
      WebkitTextFillColor: 'rgb(246 239 228 / 55%) !important',
      opacity: 1,
    },
    '& .MuiInputLabel-root': {
      color: theme.muted,
    },
    '& .MuiInputLabel-root.Mui-focused': {
      color: theme.accent,
    },
    '& .MuiSelect-icon': {
      color: theme.accent,
    },
    '& .MuiButton-contained': {
      borderRadius: 0,
      fontWeight: 800,
      letterSpacing: '0.04em',
      boxShadow: '3px 3px 0 rgb(0 0 0 / 85%)',
      border: `2px solid ${theme.accent}`,
      textTransform: 'none',
      bgcolor: theme.namePlate,
      color: theme.text,
      '&:hover': {
        bgcolor: '#6e3a82',
        boxShadow: '2px 2px 0 rgb(0 0 0 / 85%)',
        transform: 'translate(1px, 1px)',
      },
      '&.Mui-disabled': {
        borderColor: 'rgb(232 184 74 / 35%)',
        bgcolor: 'rgb(36 24 16 / 90%)',
        color: 'rgb(246 239 228 / 45%)',
        boxShadow: 'none',
      },
    },
    '& .MuiButton-containedPrimary': {
      bgcolor: theme.namePlate,
      color: theme.text,
      '&:hover': {
        bgcolor: '#6e3a82',
      },
      '&.Mui-disabled': {
        bgcolor: 'rgb(36 24 16 / 90%)',
        color: 'rgb(246 239 228 / 45%)',
      },
    },
    '& .MuiButton-containedSecondary': {
      bgcolor: '#3a261c',
      color: theme.text,
      '&:hover': {
        bgcolor: '#4a3226',
      },
    },
    '& .MuiButton-containedError': {
      bgcolor: '#6b2a2a',
      color: theme.text,
      borderColor: '#e07070',
    },
    '& .MuiChip-root': {
      borderRadius: 0,
      borderWidth: 2,
      fontWeight: 800,
    },
    '& .MuiChip-outlinedPrimary': {
      borderColor: '#3ecf6a',
      color: '#9ad08f',
    },
    '& .MuiAlert-root': {
      borderRadius: 0,
      border: '2px solid rgb(232 184 74 / 40%)',
    },
  }
}

export function themeSectionSx(theme: GameTheme): SxProps<Theme> {
  return {
    display: 'grid',
    gap: 1.5,
    pt: 1,
    borderTop: 1,
    borderColor: theme.id === 'pixel-art' ? 'rgb(232 184 74 / 35%)' : 'divider',
  }
}

export function themeInsetSx(theme: GameTheme): SxProps<Theme> {
  if (theme.id !== 'pixel-art') {
    return {
      display: 'flex',
      alignItems: 'center',
      justifyContent: 'space-between',
      gap: 1.5,
      p: 1.25,
      bgcolor: '#fffdf8',
      border: 1,
      borderColor: 'divider',
      borderRadius: 1,
    }
  }

  return {
    display: 'flex',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 1.5,
    p: 1.25,
    bgcolor: 'rgb(0 0 0 / 28%)',
    border: `2px solid ${theme.panelBorder}`,
    borderRadius: 0,
    color: theme.text,
  }
}

export function themeFeedSx(theme: GameTheme): SxProps<Theme> {
  if (theme.id !== 'pixel-art') {
    return {
      display: 'grid',
      gridTemplateRows: 'auto minmax(0, 1fr) auto',
      gap: 1.25,
      p: 2,
      minHeight: { xs: 280, md: 420 },
      height: '100%',
      bgcolor: 'background.paper',
      borderRadius: 2,
      boxShadow: '0 18px 40px rgb(0 0 0 / 25%)',
    }
  }

  return {
    display: 'grid',
    gridTemplateRows: 'auto minmax(0, 1fr) auto',
    gap: 1.25,
    p: 2,
    minHeight: { xs: 280, md: 420 },
    height: '100%',
    borderRadius: 0,
    bgcolor: '#241810',
    color: theme.text,
    border: `4px solid ${theme.accent}`,
    boxShadow: '6px 6px 0 rgb(0 0 0 / 85%)',
    backgroundImage: `linear-gradient(180deg, #3a261c 0%, #241810 55%, #1a120e 100%)`,
    '& .MuiTypography-root': { color: theme.text },
    '& .MuiTypography-colorTextSecondary, & .MuiTypography-body2': {
      color: `${theme.muted} !important`,
    },
    '& .MuiLink-root': { color: theme.accent },
    '& .MuiOutlinedInput-root': {
      bgcolor: '#1a1210',
      color: theme.text,
      borderRadius: 0,
      '& fieldset': { borderColor: 'rgb(232 184 74 / 55%)', borderWidth: 2 },
    },
    '& .MuiInputLabel-root': { color: theme.muted },
    '& .MuiButton-contained': {
      borderRadius: 0,
      boxShadow: '3px 3px 0 rgb(0 0 0 / 85%)',
      border: `2px solid ${theme.accent}`,
      bgcolor: theme.namePlate,
      color: theme.text,
    },
  }
}
