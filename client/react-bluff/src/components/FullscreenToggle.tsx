import { useCallback, useEffect, useState } from 'react'
import Fab from '@mui/material/Fab'
import FullscreenIcon from '@mui/icons-material/Fullscreen'
import FullscreenExitIcon from '@mui/icons-material/FullscreenExit'
import { useGameTheme } from '../gameThemes/GameThemeProvider'

function getFullscreenElement(): Element | null {
  const doc = document as Document & {
    webkitFullscreenElement?: Element | null
  }
  return document.fullscreenElement ?? doc.webkitFullscreenElement ?? null
}

function requestFullscreen(el: Element) {
  const node = el as Element & {
    webkitRequestFullscreen?: () => Promise<void> | void
  }
  if (el.requestFullscreen) {
    return el.requestFullscreen()
  }
  if (node.webkitRequestFullscreen) {
    return Promise.resolve(node.webkitRequestFullscreen())
  }
  return Promise.reject(new Error('Fullscreen not supported'))
}

function exitFullscreen() {
  const doc = document as Document & {
    webkitExitFullscreen?: () => Promise<void> | void
  }
  if (document.exitFullscreen) {
    return document.exitFullscreen()
  }
  if (doc.webkitExitFullscreen) {
    return Promise.resolve(doc.webkitExitFullscreen())
  }
  return Promise.reject(new Error('Fullscreen not supported'))
}

type FullscreenToggleProps = {
  /** Compact control for the in-game top-right chrome. */
  size?: 'small' | 'medium'
}

/** Toggle browser fullscreen on the app shell (helps hide chrome on phones). */
export default function FullscreenToggle({ size = 'medium' }: FullscreenToggleProps) {
  const { theme } = useGameTheme()
  const [active, setActive] = useState(false)
  const [supported, setSupported] = useState(true)
  const compact = size === 'small'

  useEffect(() => {
    const doc = document as Document & {
      webkitFullscreenEnabled?: boolean
    }
    setSupported(Boolean(document.fullscreenEnabled || doc.webkitFullscreenEnabled))

    const sync = () => setActive(Boolean(getFullscreenElement()))
    document.addEventListener('fullscreenchange', sync)
    document.addEventListener('webkitfullscreenchange', sync as EventListener)
    sync()
    return () => {
      document.removeEventListener('fullscreenchange', sync)
      document.removeEventListener('webkitfullscreenchange', sync as EventListener)
    }
  }, [])

  const toggle = useCallback(() => {
    const shell = document.querySelector('.app-orient') || document.documentElement
    if (getFullscreenElement()) {
      void exitFullscreen().catch(() => {})
      return
    }
    void requestFullscreen(shell).catch(() => setSupported(false))
  }, [])

  if (!supported) {
    return null
  }

  return (
    <Fab
      size={compact ? 'small' : 'medium'}
      color="inherit"
      aria-label={active ? 'Exit fullscreen' : 'Enter fullscreen'}
      aria-pressed={active}
      onClick={toggle}
      sx={{
        bgcolor: theme.panel,
        color: active ? theme.accent : theme.text,
        border: `1px solid ${active ? theme.accent : theme.panelBorder}`,
        boxShadow: compact ? '0 4px 12px rgb(0 0 0 / 35%)' : '0 8px 20px rgb(0 0 0 / 40%)',
        flexShrink: 0,
        '&:hover': {
          bgcolor: theme.panel,
          borderColor: theme.accent,
          color: theme.accent,
        },
      }}
    >
      {active ? (
        <FullscreenExitIcon fontSize={compact ? 'small' : 'medium'} />
      ) : (
        <FullscreenIcon fontSize={compact ? 'small' : 'medium'} />
      )}
    </Fab>
  )
}
