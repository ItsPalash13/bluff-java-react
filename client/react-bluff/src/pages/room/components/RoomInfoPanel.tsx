import { useEffect, useRef, useState } from 'react'
import Box from '@mui/material/Box'
import IconButton from '@mui/material/IconButton'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import InfoOutlinedIcon from '@mui/icons-material/InfoOutlined'
import { themeIconColor, themePopoverSx, useGameTheme } from '../../../themes'

type RoomInfoPanelProps = {
  tableStatus: string
  dealHint: string
  waitHint: string
  showWaitHint: boolean
}

export default function RoomInfoPanel({
  tableStatus,
  dealHint,
  waitHint,
  showWaitHint,
}: RoomInfoPanelProps) {
  const { theme } = useGameTheme()
  const [infoOpen, setInfoOpen] = useState(false)
  const infoRootRef = useRef<HTMLDivElement | null>(null)

  // Local panel (no MUI Popover) so it rotates with `.app-orient`.
  useEffect(() => {
    if (!infoOpen) {
      return undefined
    }
    function onPointerDown(event: PointerEvent) {
      const root = infoRootRef.current
      if (root && event.target instanceof Node && !root.contains(event.target)) {
        setInfoOpen(false)
      }
    }
    function onKeyDown(event: KeyboardEvent) {
      if (event.key === 'Escape') {
        setInfoOpen(false)
      }
    }
    document.addEventListener('pointerdown', onPointerDown)
    document.addEventListener('keydown', onKeyDown)
    return () => {
      document.removeEventListener('pointerdown', onPointerDown)
      document.removeEventListener('keydown', onKeyDown)
    }
  }, [infoOpen])

  return (
    <Box
      ref={infoRootRef}
      sx={{ position: 'absolute', top: 10, right: 10, zIndex: 2 }}
    >
      <IconButton
        aria-label="Table info"
        aria-expanded={infoOpen}
        size="small"
        onClick={() => setInfoOpen((open) => !open)}
        sx={{
          color: themeIconColor(theme),
        }}
      >
        <InfoOutlinedIcon fontSize="small" />
      </IconButton>
      {infoOpen ? (
        <Paper elevation={8} sx={themePopoverSx(theme)}>
          <Stack spacing={0.75} useFlexGap>
            <Typography variant="body2">{tableStatus}</Typography>
            <Typography variant="body2">{dealHint}</Typography>
            {showWaitHint ? <Typography variant="body2">{waitHint}</Typography> : null}
          </Stack>
        </Paper>
      ) : null}
    </Box>
  )
}
