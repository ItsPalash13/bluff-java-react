import { useEffect, useRef, useState } from 'react'
import Box from '@mui/material/Box'
import Fab from '@mui/material/Fab'
import ListItemIcon from '@mui/material/ListItemIcon'
import ListItemText from '@mui/material/ListItemText'
import MenuItem from '@mui/material/MenuItem'
import MenuList from '@mui/material/MenuList'
import Paper from '@mui/material/Paper'
import PaletteOutlinedIcon from '@mui/icons-material/PaletteOutlined'
import CheckIcon from '@mui/icons-material/Check'
import { useGameTheme } from '../gameThemes/GameThemeProvider'
import type { GameThemeId } from '../gameThemes'

/**
 * Theme FAB + local dropdown (no MUI Menu/Popper).
 * Parent dock owns placement so FABs stack cleanly under `.app-orient` rotate.
 */
export default function ThemePicker() {
  const { themeId, themes, setThemeId, theme } = useGameTheme()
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

  function selectTheme(id: GameThemeId) {
    setThemeId(id)
    setOpen(false)
  }

return (
    <Box
      ref={rootRef}
      sx={{
        position: 'relative',
        display: 'inline-flex',
        flexDirection: 'column',
        alignItems: 'flex-end',
      }}
    >
      {open ? (
        <Paper
          elevation={8}
          sx={{
            position: 'absolute',
            // Open beside the FAB so the vertical corner stack stays clear
            right: 'calc(100% + 8px)',
            bottom: 0,
            zIndex: 2,
            minWidth: 180,
            bgcolor: '#1c1915',
            color: '#f6efe4',
            border: '1px solid rgb(232 184 74 / 40%)',
          }}
        >
          <MenuList aria-label="Theme" autoFocusItem={open} dense>
            {themes.map((entry) => {
              const selected = entry.id === themeId
              return (
                <MenuItem
                  key={entry.id}
                  selected={selected}
                  onClick={() => selectTheme(entry.id)}
                  sx={{
                    '&.Mui-selected': {
                      bgcolor: 'rgb(232 184 74 / 18%)',
                    },
                    '&.Mui-selected:hover': {
                      bgcolor: 'rgb(232 184 74 / 26%)',
                    },
                  }}
                >
                  <ListItemIcon sx={{ color: selected ? '#e8b84a' : 'rgb(246 239 228 / 55%)' }}>
                    {selected ? <CheckIcon fontSize="small" /> : <Box sx={{ width: 20 }} />}
                  </ListItemIcon>
                  <ListItemText primary={entry.label} />
                </MenuItem>
              )
            })}
          </MenuList>
        </Paper>
      ) : null}
      <Fab
        size="medium"
        color="inherit"
        aria-label="Change theme"
        aria-haspopup="menu"
        aria-expanded={open ? 'true' : undefined}
        onClick={() => setOpen((prev) => !prev)}
        sx={{
          bgcolor: theme.panel,
          color: theme.text,
          border: `1px solid ${theme.panelBorder}`,
          boxShadow: '0 8px 20px rgb(0 0 0 / 40%)',
          '&:hover': {
            bgcolor: theme.panel,
            borderColor: theme.accent,
            color: theme.accent,
          },
        }}
      >
        <PaletteOutlinedIcon />
      </Fab>
    </Box>
  )
}
