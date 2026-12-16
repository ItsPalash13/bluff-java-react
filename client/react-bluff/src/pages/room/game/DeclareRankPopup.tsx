import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Dialog from '@mui/material/Dialog'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'

type DeclareRankPopupProps = {
  open: boolean
  ranks: string[]
  selectedRank: string | null
  formatRank: (rank: string) => string
  onSelect: (rank: string) => void
  onClose?: () => void
}

export default function DeclareRankPopup({
  open,
  ranks,
  selectedRank,
  formatRank,
  onSelect,
  onClose,
}: DeclareRankPopupProps) {
  return (
    <Dialog
      open={open}
      onClose={onClose}
      aria-labelledby="declare-rank-title"
      // Stay inside `.game-table` so phone portrait rotate applies and backdrop is full-bleed.
      disablePortal
      slotProps={{
        root: {
          sx: {
            position: 'absolute',
            inset: 0,
            zIndex: 1400,
          },
        },
        backdrop: {
          sx: {
            position: 'absolute',
            inset: 0,
            bgcolor: 'rgb(0 0 0 / 55%)',
          },
        },
        paper: {
          sx: {
            m: 2,
            px: 2.5,
            pt: 3.5,
            pb: 2.5,
            minWidth: 'min(92%, 420px)',
            borderRadius: 3,
            bgcolor: '#5b2d82',
            backgroundImage: 'linear-gradient(180deg, #6b3fa0 0%, #4a2270 100%)',
            border: '2px solid rgb(232 184 74 / 55%)',
            boxShadow: '0 16px 40px rgb(0 0 0 / 55%)',
            overflow: 'visible',
          },
        },
      }}
    >
      <Box
        id="declare-rank-title"
        sx={{
          position: 'absolute',
          left: '50%',
          top: -16,
          transform: 'translateX(-50%)',
          px: 2.5,
          py: 0.75,
          borderRadius: 1.5,
          bgcolor: '#e8b84a',
          color: '#5a2a12',
          fontWeight: 800,
          fontSize: '0.85rem',
          letterSpacing: '0.04em',
          whiteSpace: 'nowrap',
          boxShadow: '0 3px 0 rgb(0 0 0 / 25%)',
        }}
      >
        SELECT CARD SERIES
      </Box>

      {ranks.length === 0 ? (
        <Typography sx={{ color: '#f6efe4', textAlign: 'center' }}>
          No cards in hand.
        </Typography>
      ) : (
        <Stack
          direction="row"
          useFlexGap
          sx={{
            flexWrap: 'wrap',
            justifyContent: 'center',
            gap: 1.25,
          }}
        >
          {ranks.map((rank) => {
            const active = selectedRank === rank
            return (
              <Button
                key={rank}
                type="button"
                onClick={() => onSelect(rank)}
                sx={{
                  minWidth: 48,
                  height: 48,
                  borderRadius: 2,
                  fontSize: '1.15rem',
                  fontWeight: 800,
                  color: '#fff',
                  bgcolor: active ? '#1f9a55' : '#2f8f5b',
                  backgroundImage: active
                    ? 'linear-gradient(180deg, #3ecf6a 0%, #1f9a55 100%)'
                    : 'linear-gradient(180deg, #45b873 0%, #2f8f5b 100%)',
                  border: active ? '2px solid #e8b84a' : '2px solid rgb(0 0 0 / 25%)',
                  boxShadow: '0 3px 0 rgb(0 0 0 / 35%)',
                  '&:hover': {
                    bgcolor: '#3aa86a',
                    backgroundImage: 'linear-gradient(180deg, #52d488 0%, #2f8f5b 100%)',
                  },
                }}
              >
                {formatRank(rank)}
              </Button>
            )
          })}
        </Stack>
      )}
    </Dialog>
  )
}
