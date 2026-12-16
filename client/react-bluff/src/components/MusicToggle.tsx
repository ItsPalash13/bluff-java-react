import Fab from '@mui/material/Fab'
import VolumeOffOutlinedIcon from '@mui/icons-material/VolumeOffOutlined'
import VolumeUpOutlinedIcon from '@mui/icons-material/VolumeUpOutlined'
import { useGameTheme } from '../gameThemes/GameThemeProvider'
import { useMusicPlayer } from '../sounds/MusicPlayerProvider'

type MusicToggleProps = {
  /** Compact control for the in-game top-right chrome. */
  size?: 'small' | 'medium'
}

/** Sound FAB — off by default; toggles music and game SFX together. */
export default function MusicToggle({ size = 'medium' }: MusicToggleProps) {
  const { theme } = useGameTheme()
  const { playing, toggle } = useMusicPlayer()
  const compact = size === 'small'

  return (
    <Fab
      size={compact ? 'small' : 'medium'}
      color="inherit"
      aria-label={playing ? 'Mute sound' : 'Unmute sound'}
      aria-pressed={playing}
      onClick={toggle}
      sx={{
        bgcolor: theme.panel,
        color: playing ? theme.accent : theme.text,
        border: `1px solid ${playing ? theme.accent : theme.panelBorder}`,
        boxShadow: compact ? '0 4px 12px rgb(0 0 0 / 35%)' : '0 8px 20px rgb(0 0 0 / 40%)',
        flexShrink: 0,
        '&:hover': {
          bgcolor: theme.panel,
          borderColor: theme.accent,
          color: theme.accent,
        },
      }}
    >
      {playing ? (
        <VolumeUpOutlinedIcon fontSize={compact ? 'small' : 'medium'} />
      ) : (
        <VolumeOffOutlinedIcon fontSize={compact ? 'small' : 'medium'} />
      )}
    </Fab>
  )
}
