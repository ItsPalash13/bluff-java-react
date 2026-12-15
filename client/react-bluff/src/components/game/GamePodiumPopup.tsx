import Avatar from '@mui/material/Avatar'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Dialog from '@mui/material/Dialog'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { avatarUrl } from '../../gameThemes'
import { useGameTheme } from '../../gameThemes/GameThemeProvider'
import type { Game } from '../../types'
import { buildLeaderboard, podiumRankLabel, type LeaderboardEntry } from './leaderboard'

type GamePodiumPopupProps = {
  game: Game | null
  open: boolean
  /** Close podium and return to the table / start-new-game lobby. */
  onBack: () => void
  /** Keep dialog inside a rotated game shell when true. */
  disablePortal?: boolean
}

const PLACE_COLORS: Record<number, string> = {
  1: '#f0c14a',
  2: '#c0c7d1',
  3: '#c47a3a',
}

function PodiumColumn({
  entry,
  height,
  avatarPx,
}: {
  entry: LeaderboardEntry
  height: number
  avatarPx: number
}) {
  const portrait = avatarUrl(entry.avatarImageId)
  const medal = PLACE_COLORS[entry.place] || '#e8b84a'

  return (
    <Stack
      spacing={1}
      useFlexGap
      sx={{
        alignItems: 'center',
        justifyContent: 'flex-end',
        flex: 1,
        minWidth: 0,
        maxWidth: 140,
      }}
    >
      <Avatar
        src={portrait || undefined}
        alt=""
        sx={{
          width: avatarPx,
          height: avatarPx,
          border: `3px solid ${medal}`,
          bgcolor: '#2f6b3a',
          boxShadow: `0 0 0 3px ${medal}44, 0 8px 18px rgb(0 0 0 / 45%)`,
          '& img': { imageRendering: 'pixelated', objectFit: 'cover' },
        }}
      >
        {(entry.label || '?').slice(0, 1).toUpperCase()}
      </Avatar>
      <Typography
        noWrap
        title={entry.label}
        sx={{
          color: '#f6efe4',
          fontWeight: 800,
          fontSize: entry.place === 1 ? '1rem' : '0.85rem',
          maxWidth: '100%',
          textAlign: 'center',
          textShadow: '0 2px 0 rgb(0 0 0 / 45%)',
        }}
      >
        {entry.label}
      </Typography>
      <Box
        sx={{
          width: '100%',
          height,
          display: 'grid',
          placeItems: 'center',
          bgcolor:
            entry.place === 1
              ? 'linear-gradient(180deg, #d4a84b, #8a5a12)'
              : entry.place === 2
                ? 'linear-gradient(180deg, #d7dde6, #7a8494)'
                : 'linear-gradient(180deg, #d29a5c, #7a4420)',
          backgroundImage:
            entry.place === 1
              ? 'linear-gradient(180deg, #e8c86a 0%, #a87420 100%)'
              : entry.place === 2
                ? 'linear-gradient(180deg, #e8edf3 0%, #8a94a4 100%)'
                : 'linear-gradient(180deg, #e0a66a 0%, #8a4a22 100%)',
          border: `3px solid ${medal}`,
          borderBottom: 'none',
          borderRadius: '8px 8px 0 0',
          boxShadow: '0 -4px 16px rgb(0 0 0 / 35%)',
        }}
      >
        <Typography
          sx={{
            fontWeight: 900,
            fontSize: entry.place === 1 ? '1.6rem' : '1.25rem',
            color: '#1a1210',
            textShadow: '0 1px 0 rgb(255 255 255 / 35%)',
            lineHeight: 1,
          }}
        >
          {podiumRankLabel(entry.place)}
        </Typography>
      </Box>
    </Stack>
  )
}

export default function GamePodiumPopup({
  game,
  open,
  onBack,
  disablePortal = false,
}: GamePodiumPopupProps) {
  const { theme } = useGameTheme()
  const ranks = game ? buildLeaderboard(game) : []
  const first = ranks.find((entry) => entry.place === 1) || null
  const second = ranks.find((entry) => entry.place === 2) || null
  const third = ranks.find((entry) => entry.place === 3) || null
  const extras = ranks.filter((entry) => entry.place > 3)
  const portalHost =
    typeof document !== 'undefined'
      ? document.querySelector('.app-orient') || document.body
      : undefined

  return (
    <Dialog
      open={open && Boolean(game)}
      onClose={onBack}
      aria-labelledby="game-podium-title"
      maxWidth={false}
      disablePortal={disablePortal}
      container={disablePortal ? undefined : portalHost}
      sx={{ zIndex: 1600 }}
      slotProps={{
        root: {
          sx: {
            zIndex: 1600,
            ...(disablePortal
              ? {
                  position: 'absolute',
                  inset: 0,
                }
              : null),
          },
        },
        backdrop: {
          sx: {
            bgcolor: 'rgb(0 0 0 / 55%)',
            ...(disablePortal ? { position: 'absolute' } : null),
          },
        },
        paper: {
          sx: {
            m: 1.5,
            px: { xs: 1.5, sm: 3 },
            pt: 2,
            pb: 1.75,
            width: 'min(94%, 520px)',
            maxHeight: 'min(92dvh, 640px)',
            overflow: 'auto',
            borderRadius: theme.id === 'pixel-art' ? 0 : 3,
            bgcolor: '#241810',
            backgroundImage:
              'linear-gradient(180deg, #3a2818 0%, #241810 55%, #1a120c 100%)',
            border: `3px solid ${theme.accent}`,
            boxShadow: '0 18px 44px rgb(0 0 0 / 55%)',
            color: theme.text,
          },
        },
      }}
    >
      <Stack spacing={2} useFlexGap sx={{ alignItems: 'center' }}>
        <Typography
          id="game-podium-title"
          sx={{
            fontWeight: 900,
            letterSpacing: '0.08em',
            fontSize: { xs: '1.15rem', sm: '1.35rem' },
            color: theme.accent,
            textShadow: '0 2px 0 rgb(0 0 0 / 55%)',
          }}
        >
          GAME OVER
        </Typography>

        {ranks.length === 0 ? (
          <Typography sx={{ color: 'rgb(246 239 228 / 70%)' }}>No finish order</Typography>
        ) : (
          <>
            <Stack
              direction="row"
              spacing={{ xs: 1, sm: 1.5 }}
              useFlexGap
              sx={{
                width: '100%',
                alignItems: 'flex-end',
                justifyContent: 'center',
                px: 0.5,
                minHeight: { xs: 160, sm: 220 },
              }}
            >
              {second ? (
                <PodiumColumn entry={second} height={72} avatarPx={52} />
              ) : (
                <Box sx={{ flex: 1, maxWidth: 140 }} />
              )}
              {first ? (
                <PodiumColumn entry={first} height={100} avatarPx={72} />
              ) : (
                <Box sx={{ flex: 1, maxWidth: 140 }} />
              )}
              {third ? (
                <PodiumColumn entry={third} height={60} avatarPx={48} />
              ) : (
                <Box sx={{ flex: 1, maxWidth: 140 }} />
              )}
            </Stack>

            {extras.length > 0 ? (
              <Stack
                direction="row"
                spacing={1.5}
                useFlexGap
                sx={{
                  flexWrap: 'wrap',
                  justifyContent: 'center',
                  pt: 0.5,
                }}
              >
                {extras.map((entry) => {
                  const portrait = avatarUrl(entry.avatarImageId)
                  return (
                    <Stack key={entry.key} spacing={0.5} useFlexGap sx={{ alignItems: 'center', width: 72 }}>
                      <Avatar
                        src={portrait || undefined}
                        alt=""
                        sx={{
                          width: 40,
                          height: 40,
                          border: `2px solid ${theme.accent}`,
                          bgcolor: '#2f6b3a',
                          '& img': { imageRendering: 'pixelated', objectFit: 'cover' },
                        }}
                      >
                        {(entry.label || '?').slice(0, 1).toUpperCase()}
                      </Avatar>
                      <Typography
                        noWrap
                        sx={{
                          fontSize: '0.7rem',
                          fontWeight: 700,
                          maxWidth: 72,
                          textAlign: 'center',
                          color: '#f6efe4',
                        }}
                      >
                        {podiumRankLabel(entry.place)} {entry.label}
                      </Typography>
                    </Stack>
                  )
                })}
              </Stack>
            ) : null}
          </>
        )}

        <Button
          type="button"
          variant="contained"
          onClick={onBack}
          sx={{
            mt: 0.5,
            minWidth: 160,
            ...(theme.id === 'pixel-art'
              ? {
                  borderRadius: 0,
                  bgcolor: theme.namePlate,
                  border: `2px solid ${theme.accent}`,
                  color: theme.text,
                  fontWeight: 800,
                }
              : null),
          }}
        >
          Back to table
        </Button>
      </Stack>
    </Dialog>
  )
}
