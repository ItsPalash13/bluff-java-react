import { useEffect, useRef, useState, type ReactNode } from 'react'
import Box from '@mui/material/Box'
import Fab from '@mui/material/Fab'
import Stack from '@mui/material/Stack'
import MoreVertIcon from '@mui/icons-material/MoreVert'
import CloseIcon from '@mui/icons-material/Close'
import { useGameTheme } from '../gameThemes/GameThemeProvider'

type UtilityMenuProps = {
  children: ReactNode
}

/**
 * One FAB that expands fullscreen / music / theme so the in-game dock stays short.
 */
export default function UtilityMenu({ children }: UtilityMenuProps) {
  const { theme } = useGameTheme()
  const [open, setOpen] = useState(false)
  const rootRef = useRef<HTMLDivElement | null>(null)

  useEffect(() => {
    if (!open) {
      return undefined
    }
    function onPointerDown(event: PointerEvent) {
      const root = rootRef.current
      if (root && event.target instanceof Node && !root.contains(event.target)) {
        setOpen(false)
      }
    }
    function onKeyDown(event: KeyboardEvent) {
      if (event.key === 'Escape') {
        setOpen(false)
      }
    }
    document.addEventListener('pointerdown', onPointerDown)
    document.addEventListener('keydown', onKeyDown)
    return () => {
      document.removeEventListener('pointerdown', onPointerDown)
      document.removeEventListener('keydown', onKeyDown)
    }
  }, [open])

  return (
    <Box
      ref={rootRef}
      sx={{
        position: 'relative',
        display: 'inline-flex',
        flexDirection: 'column',
        alignItems: 'flex-end',
        gap: 1.25,
      }}
    >
      {open ? (
        <Stack
          spacing={1.25}
          useFlexGap
          sx={{ alignItems: 'flex-end' }}
          aria-label="Utilities"
        >
          {children}
        </Stack>
      ) : null}
      <Fab
        size="medium"
        color="inherit"
        aria-label={open ? 'Close menu' : 'Open menu'}
        aria-expanded={open}
        onClick={() => setOpen((prev) => !prev)}
        sx={{
          bgcolor: theme.panel,
          color: open ? theme.accent : theme.text,
          border: `1px solid ${open ? theme.accent : theme.panelBorder}`,
          boxShadow: '0 8px 20px rgb(0 0 0 / 40%)',
          '&:hover': {
            bgcolor: theme.panel,
            borderColor: theme.accent,
            color: theme.accent,
          },
        }}
      >
        {open ? <CloseIcon /> : <MoreVertIcon />}
      </Fab>
    </Box>
  )
}
