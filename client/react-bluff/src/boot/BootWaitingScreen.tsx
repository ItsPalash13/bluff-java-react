import Box from '@mui/material/Box'
import Paper from '@mui/material/Paper'
import BootProgressPanel from './BootProgressPanel'
import { themePanelSx, themeSurfaceSx, useGameTheme } from '../themes'

type BootWaitingScreenProps = {
  progress: number
  label: string
}

/** Home-surface wait UI: progress card + Bluff wordmark at the bottom. */
export default function BootWaitingScreen({ progress, label }: BootWaitingScreenProps) {
  const { theme } = useGameTheme()

  return (
    <Box
      component="main"
      sx={{
        ...themeSurfaceSx(theme, 'home'),
        position: 'relative',
        display: 'grid',
        placeItems: 'center',
        p: 3,
      }}
    >
      <Paper sx={themePanelSx(theme)}>
        <BootProgressPanel progress={progress} label={label} />
      </Paper>
      <Box
        component="img"
        src="/bluff.png"
        alt="Bluff Casino"
        sx={{
          position: 'absolute',
          left: '50%',
          bottom: 'max(28px, 4vh)',
          transform: 'translateX(-50%)',
          width: 'min(40vw, 140px)',
          height: 'auto',
          imageRendering: 'pixelated',
          pointerEvents: 'none',
        }}
      />
    </Box>
  )
}
