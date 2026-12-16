import Box from '@mui/material/Box'
import Typography from '@mui/material/Typography'
import { useGameTheme } from '../themes'

type BootProgressPanelProps = {
  progress: number
  label: string
}

/** Imaginary boot progress card for home / auth waiting states. */
export default function BootProgressPanel({ progress, label }: BootProgressPanelProps) {
  const { theme } = useGameTheme()
  const pct = Math.max(0, Math.min(100, progress))

  return (
    <Box
      sx={{
        width: '100%',
        display: 'grid',
        gap: 1.75,
        justifyItems: 'center',
        textAlign: 'center',
      }}
    >
      <Box
        component="img"
        src="/favicon.png"
        alt=""
        sx={{ width: 132, height: 'auto', imageRendering: 'pixelated' }}
      />
      <Box
        role="progressbar"
        aria-valuemin={0}
        aria-valuemax={100}
        aria-valuenow={Math.round(pct)}
        sx={{
          width: '100%',
          height: 14,
          border: `2px solid ${theme.panelBorder}`,
          borderRadius: '4px',
          bgcolor: 'rgb(0 0 0 / 35%)',
          overflow: 'hidden',
        }}
      >
        <Box
          sx={{
            height: '100%',
            width: `${pct.toFixed(1)}%`,
            background: `linear-gradient(90deg, ${theme.accent}, #f3d27a)`,
            boxShadow: `0 0 12px color-mix(in srgb, ${theme.accent} 45%, transparent)`,
            transition: 'width 0.12s linear',
          }}
        />
      </Box>
      <Typography
        key={label}
        variant="body2"
        color="text.secondary"
        sx={{
          m: 0,
          minHeight: '1.25em',
          animation: 'boot-label-in 0.35s ease',
          '@keyframes boot-label-in': {
            from: { opacity: 0, transform: 'translateY(4px)' },
            to: { opacity: 1, transform: 'translateY(0)' },
          },
        }}
      >
        {label}
      </Typography>
    </Box>
  )
}
