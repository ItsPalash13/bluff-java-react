import type { ReactNode } from 'react'
import Box from '@mui/material/Box'

type SpeechBubbleProps = {
  text?: string
  children?: ReactNode
  large?: boolean
  /** Tighter padding/type for phone table seats. */
  compact?: boolean
  /** Max width in px, or a CSS length */
  maxWidth?: number | string
  /** Tail points toward the speaker */
  tail?: 'bottom' | 'top' | 'left' | 'right'
  /**
   * Where the tail sits on the bubble (for top/bottom tails).
   * `left` → body opens right; `right` → body opens left; `center` → classic.
   */
  tailAlign?: 'left' | 'right' | 'center'
}

/** Rounded chat bubble with a directional tail. */
export default function SpeechBubble({
  text,
  children,
  large = false,
  compact = false,
  maxWidth,
  tail = 'bottom',
  tailAlign = 'center',
}: SpeechBubbleProps) {
  const widthCap = maxWidth ?? (compact ? 168 : large ? 280 : 220)
  const sideTail = tail === 'left' || tail === 'right'
  const towardBottom = tail === 'bottom'
  const towardTop = tail === 'top'

  const padX = compact ? 1 : 1.5
  const padY = compact ? 0.55 : 1
  const fontSize = compact ? '0.68rem' : large ? '0.9rem' : '0.8rem'
  const gap = compact ? 0.45 : 0.75

  const horiz =
    sideTail
      ? { left: 'auto' as const, right: 'auto' as const, transform: 'none' }
      : tailAlign === 'left'
        ? { left: 22, right: 'auto' as const, transform: 'none' }
        : tailAlign === 'right'
          ? { left: 'auto' as const, right: 22, transform: 'none' }
          : { left: '50%', right: 'auto' as const, transform: 'translateX(-50%)' }

  const horizInner =
    sideTail
      ? { left: 'auto' as const, right: 'auto' as const, transform: 'none' }
      : tailAlign === 'left'
        ? { left: 24, right: 'auto' as const, transform: 'none' }
        : tailAlign === 'right'
          ? { left: 'auto' as const, right: 24, transform: 'none' }
          : { left: '50%', right: 'auto' as const, transform: 'translateX(-50%)' }

  const afterTail = sideTail
    ? tail === 'left'
      ? {
          left: -11,
          top: '50%',
          transform: 'translateY(-50%)',
          borderTop: '9px solid transparent',
          borderBottom: '9px solid transparent',
          borderRight: '11px solid #111',
        }
      : {
          right: -11,
          top: '50%',
          transform: 'translateY(-50%)',
          borderTop: '9px solid transparent',
          borderBottom: '9px solid transparent',
          borderLeft: '11px solid #111',
        }
    : towardBottom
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
        }

  const beforeTail = sideTail
    ? tail === 'left'
      ? {
          left: -7,
          top: '50%',
          transform: 'translateY(-50%)',
          borderTop: '7px solid transparent',
          borderBottom: '7px solid transparent',
          borderRight: '8px solid #fff',
        }
      : {
          right: -7,
          top: '50%',
          transform: 'translateY(-50%)',
          borderTop: '7px solid transparent',
          borderBottom: '7px solid transparent',
          borderLeft: '8px solid #fff',
        }
    : towardBottom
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
        }

  return (
    <Box
      role="status"
      sx={{
        position: 'relative',
        width: 'max-content',
        maxWidth: widthCap,
        px: padX,
        py: padY,
        mt: towardTop ? 1.25 : 0,
        mb: towardBottom ? 1.25 : 0,
        ml: tail === 'left' ? 1.25 : 0,
        mr: tail === 'right' ? 1.25 : 0,
        borderRadius: compact ? '12px' : '18px',
        bgcolor: '#fff',
        color: '#111',
        border: compact ? '2px solid #111' : '2.5px solid #111',
        boxShadow: '0 4px 10px rgb(0 0 0 / 25%)',
        fontSize,
        fontWeight: 700,
        lineHeight: 1.25,
        textAlign: 'center',
        pointerEvents: 'none',
        whiteSpace: 'nowrap',
        overflow: 'visible',
        display: 'inline-flex',
        alignItems: 'center',
        justifyContent: 'center',
        gap,
        '&::after': {
          content: '""',
          position: 'absolute',
          width: 0,
          height: 0,
          left: horiz.left,
          right: horiz.right,
          transform: horiz.transform,
          ...afterTail,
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
          ...beforeTail,
        },
      }}
    >
      {children ?? text}
    </Box>
  )
}
