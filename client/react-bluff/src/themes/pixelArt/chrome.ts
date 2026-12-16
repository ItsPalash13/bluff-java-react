import type { ThemeChrome } from '../types'

/** Pixel board chrome — sharp corners, gold borders, deep MUI overrides. */
export function pixelChrome(tokens: {
  accent: string
  text: string
  muted: string
  namePlate: string
  panelBorder: string
}): ThemeChrome {
  const { accent, text, muted, namePlate, panelBorder } = tokens

  const panelDeep = {
    '& .MuiTypography-overline': {
      color: accent,
      letterSpacing: '0.16em',
      fontWeight: 800,
    },
    '& .MuiTypography-h1, & .MuiTypography-h6': {
      color: text,
      fontFamily: 'Georgia, "Times New Roman", serif',
      textShadow: '2px 2px 0 rgb(0 0 0 / 55%)',
    },
    '& .MuiTypography-root': {
      color: text,
    },
    '& .MuiTypography-colorTextSecondary, & .MuiTypography-body2': {
      color: `${muted} !important`,
    },
    '& .MuiLink-root': {
      color: accent,
      fontWeight: 800,
      textDecorationColor: accent,
    },
    '& .MuiDivider-root, & [class*="MuiBox-root"]': {
      borderColor: 'rgb(232 184 74 / 35%)',
    },
    '& .MuiOutlinedInput-root': {
      bgcolor: '#1a1210',
      color: text,
      borderRadius: 0,
      '& fieldset': {
        borderColor: 'rgb(232 184 74 / 55%)',
        borderWidth: 2,
      },
      '&:hover fieldset': {
        borderColor: accent,
      },
      '&.Mui-focused fieldset': {
        borderColor: accent,
        borderWidth: 2,
      },
    },
    '& .MuiInputBase-input, & .MuiSelect-select': {
      color: `${text} !important`,
      WebkitTextFillColor: `${text} !important`,
    },
    '& .Mui-disabled .MuiInputBase-input, & .Mui-disabled .MuiSelect-select': {
      color: 'rgb(246 239 228 / 55%) !important',
      WebkitTextFillColor: 'rgb(246 239 228 / 55%) !important',
      opacity: 1,
    },
    '& .MuiInputLabel-root': {
      color: muted,
    },
    '& .MuiInputLabel-root.Mui-focused': {
      color: accent,
    },
    '& .MuiSelect-icon': {
      color: accent,
    },
    '& .MuiButton-contained': {
      borderRadius: 0,
      fontWeight: 800,
      letterSpacing: '0.04em',
      boxShadow: '3px 3px 0 rgb(0 0 0 / 85%)',
      border: `2px solid ${accent}`,
      textTransform: 'none',
      bgcolor: namePlate,
      color: text,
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
      bgcolor: namePlate,
      color: text,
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
      color: text,
      '&:hover': {
        bgcolor: '#4a3226',
      },
    },
    '& .MuiButton-containedError': {
      bgcolor: '#6b2a2a',
      color: text,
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
  } as const

  return {
    radius: 0,
    dialogRadius: 0,
    kickRadius: 0,
    linkColor: accent,
    iconColor: accent,
    sectionBorderColor: 'rgb(232 184 74 / 35%)',
    insetBg: 'rgb(0 0 0 / 28%)',
    insetBorderColor: panelBorder,
    insetBorderWidth: 2,
    panelBase: {
      p: 3,
      display: 'grid',
      gap: 1.75,
      borderRadius: 0,
      bgcolor: '#241810',
      color: text,
      border: `4px solid ${accent}`,
      boxShadow: '6px 6px 0 rgb(0 0 0 / 85%)',
      backgroundImage: `linear-gradient(180deg, #3a261c 0%, #241810 55%, #1a120e 100%)`,
    },
    panelDeep,
    feedBase: {
      display: 'grid',
      gridTemplateRows: 'auto minmax(0, 1fr) auto',
      gap: 1.25,
      p: 2,
      minHeight: { xs: 280, md: 420 },
      height: '100%',
      borderRadius: 0,
      bgcolor: '#241810',
      color: text,
      border: `4px solid ${accent}`,
      boxShadow: '6px 6px 0 rgb(0 0 0 / 85%)',
      backgroundImage: `linear-gradient(180deg, #3a261c 0%, #241810 55%, #1a120e 100%)`,
    },
    feedDeep: {
      '& .MuiTypography-root': { color: text },
      '& .MuiTypography-colorTextSecondary, & .MuiTypography-body2': {
        color: `${muted} !important`,
      },
      '& .MuiLink-root': { color: accent },
      '& .MuiOutlinedInput-root': {
        bgcolor: '#1a1210',
        color: text,
        borderRadius: 0,
        '& fieldset': { borderColor: 'rgb(232 184 74 / 55%)', borderWidth: 2 },
      },
      '& .MuiInputLabel-root': { color: muted },
      '& .MuiButton-contained': {
        borderRadius: 0,
        boxShadow: '3px 3px 0 rgb(0 0 0 / 85%)',
        border: `2px solid ${accent}`,
        bgcolor: namePlate,
        color: text,
      },
    },
    selectSx: {
      bgcolor: '#1a1210',
      color: text,
      borderRadius: 0,
      '.MuiSelect-select': {
        color: text,
        WebkitTextFillColor: text,
      },
    },
    menuPaperSx: {
      bgcolor: '#241810',
      color: text,
      border: `2px solid ${accent}`,
      borderRadius: 0,
    },
    composeExtraSx: {
      borderRadius: 0,
      bgcolor: '#241810',
      border: `3px solid ${accent}`,
      boxShadow: '4px 4px 0 rgb(0 0 0 / 85%)',
      '& .MuiOutlinedInput-root': {
        bgcolor: '#1a1210',
        color: text,
        borderRadius: 0,
        '& fieldset': { borderColor: 'rgb(232 184 74 / 55%)', borderWidth: 2 },
      },
      '& .MuiInputBase-input': { color: text },
      '& .MuiButton-contained': {
        borderRadius: 0,
        minWidth: 48,
        bgcolor: namePlate,
        border: `2px solid ${accent}`,
        color: text,
      },
    },
    popoverExtraSx: {
      borderRadius: 0,
      bgcolor: '#241810',
      color: text,
      border: `2px solid ${accent}`,
    },
    containedButtonSx: {
      borderRadius: 0,
      bgcolor: namePlate,
      border: `2px solid ${accent}`,
      color: text,
      fontWeight: 800,
    },
    avatar: {
      selectedBorder: accent,
      idleBorder: 'rgb(232 184 74 / 35%)',
      bgcolor: 'rgb(0 0 0 / 35%)',
      radius: 0,
      labelColor: muted,
      selectedGlow: `${accent}44`,
    },
  }
}
