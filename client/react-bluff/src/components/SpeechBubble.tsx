import type { ReactNode } from 'react'
import Box from '@mui/material/Box'

type SpeechBubbleProps = {
  text?: string
  children?: ReactNode
  large?: boolean
  /** Max width in px, or a CSS length */
  maxWidth?: number | string
  /** Tail points toward the speaker (vertical) */
  tail?: 'bottom' | 'top'
  /**
   * Where the tail sits on the bubble horizontally.
   * `left` → body opens right; `right` → body opens left; `center` → classic.
   */
  tailAlign?: 'left' | 'right' | 'center'
}

/** Rounded chat bubble with a directional tail. */
export default function SpeechBubble({
  text,
  children,
  large = false,
  maxWidth,
  tail = 'bottom',
  tailAlign = 'center',
}: SpeechBubbleProps) {
  const widthCap = maxWidth ?? (large ? 280 : 220)
  const towardBottom = tail === 'bottom'

  const horiz =
    tailAlign === 'left'
      ? { left: 22, right: 'auto' as const, transform: 'none' }
      : tailAlign === 'right'
        ? { left: 'auto' as const, right: 22, transform: 'none' }
        : { left: '50%', right: 'auto' as const, transform: 'translateX(-50%)' }

  const horizInner =
    tailAlign === 'left'
      ? { left: 24, right: 'auto' as const, transform: 'none' }
      : tailAlign === 'right'
        ? { left: 'auto' as const, right: 24, transform: 'none' }
        : { left: '50%', right: 'auto' as const, transform: 'translateX(-50%)' }

  return (
    <Box
      role="status"
      sx={{
        position: 'relative',
        width: 'max-content',
        maxWidth: widthCap,
        px: 1.5,
        py: 1,
        mt: towardBottom ? 0 : 1.25,
        mb: towardBottom ? 1.25 : 0,
        borderRadius: '18px',
        bgcolor: '#fff',
        color: '#111',
        border: '2.5px solid #111',
        boxShadow: '0 4px 10px rgb(0 0 0 / 25%)',
        fontSize: large ? '0.9rem' : '0.8rem',
        fontWeight: 700,
        lineHeight: 1.3,
        textAlign: 'center',
        pointerEvents: 'none',
        whiteSpace: 'nowrap',
        overflow: 'visible',
        display: 'inline-flex',
        alignItems: 'center',
        justifyContent: 'center',
        gap: 0.75,
        '&::after': {
          content: '""',
          position: 'absolute',
          width: 0,
          height: 0,
          left: horiz.left,
          right: horiz.right,
          transform: horiz.transform,
          ...(towardBottom
            ? {
                bottom: -11,
                borderLeft: '9px solid transparent',
                borderRight: '9px solid transparent',
                borderTop: '11px solid #111',
              }
            : {
                top: -11,
                borderLeft: '9px solid transparent',
                borderRight: '9px solid transparent',
                borderBottom: '11px solid #111',
              }),
        },
        '&::before': {
          content: '""',
          position: 'absolute',
          zIndex: 1,
          width: 0,
          height: 0,
          left: horizInner.left,
          right: horizInner.right,
          transform: horizInner.transform,
          ...(towardBottom
            ? {
                bottom: -7,
                borderLeft: '7px solid transparent',
                borderRight: '7px solid transparent',
                borderTop: '8px solid #fff',
              }
            : {
                top: -7,
                borderLeft: '7px solid transparent',
                borderRight: '7px solid transparent',
                borderBottom: '8px solid #fff',
              }),
        },
      }}
    >
      {children ?? text}
    </Box>
  )
}
