import { useEffect, useRef } from 'react'
import Avatar from '@mui/material/Avatar'
import Box from '@mui/material/Box'
import Dialog from '@mui/material/Dialog'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { avatarUrl, useGameTheme } from '../../../themes'
import { initials } from '../../../lib/initials'
import type { PlayingCard } from '../../../types'

export type ChallengeResultInfo = {
  bluffCaught: boolean
  winnerName: string
  loserName: string
  winnerIsYou?: boolean
  loserIsYou?: boolean
  winnerAvatarImageId?: string | null
  loserAvatarImageId?: string | null
  cards: PlayingCard[]
}

function challengeHeadline(result: ChallengeResultInfo) {
  const a = result.winnerIsYou ? 'You' : result.winnerName
  const b = result.loserIsYou ? 'you' : result.loserName
  return `${a} ${result.bluffCaught ? 'caught' : 'tricked'} ${b}!`
}

type ChallengeResultPopupProps = {
  result: ChallengeResultInfo | null
  onDone: () => void
  durationMs?: number
}

function formatRank(rank: string) {
  const map: Record<string, string> = {
    ACE: 'A',
    JACK: 'J',
    QUEEN: 'Q',
    KING: 'K',
  }
  return map[rank] || rank.replace(/^_/, '')
}

function formatSuit(suit: string) {
  const map: Record<string, string> = {
    HEARTS: '♥',
    DIAMONDS: '♦',
    CLUBS: '♣',
    SPADES: '♠',
  }
  return map[suit] || suit
}

function SideColumn({
  name,
  badge,
  badgeColor,
  avatarImageId,
}: {
  name: string
  badge: string
  badgeColor: string
  avatarImageId?: string | null
}) {
  const portrait = avatarUrl(avatarImageId)
  return (
    <Stack spacing={0.75} useFlexGap sx={{ alignItems: 'center', minWidth: 88, flex: '0 0 auto' }}>
      <Typography
        sx={{
          color: badgeColor,
          fontWeight: 900,
          letterSpacing: '0.08em',
          fontSize: '0.95rem',
          textShadow: `0 2px 0 rgb(0 0 0 / 45%), 0 0 12px ${badgeColor}88`,
          lineHeight: 1,
        }}
      >
        {badge}
      </Typography>
      <Avatar
        src={portrait || undefined}
        alt=""
        sx={{
          width: 72,
          height: 72,
          fontSize: '1.35rem',
          fontWeight: 800,
          bgcolor: '#3a2448',
          color: '#f6efe4',
          border: '3px solid #3ecf6a',
          boxShadow: '0 6px 16px rgb(0 0 0 / 40%)',
          '& img': { imageRendering: 'pixelated', objectFit: 'cover' },
        }}
      >
        {portrait ? null : initials(name)}
      </Avatar>
      <Typography
        sx={{
          color: '#f6efe4',
          fontWeight: 700,
          fontSize: '0.85rem',
          maxWidth: 100,
          textAlign: 'center',
          overflow: 'hidden',
          textOverflow: 'ellipsis',
          whiteSpace: 'nowrap',
        }}
      >
        {name}
      </Typography>
    </Stack>
  )
}

export default function ChallengeResultPopup({
  result,
  onDone,
  durationMs = 3000,
}: ChallengeResultPopupProps) {
  const { theme } = useGameTheme()
  const onDoneRef = useRef(onDone)
  onDoneRef.current = onDone

  useEffect(() => {
    if (!result) {
      return undefined
    }
    const id = window.setTimeout(() => onDoneRef.current(), durationMs)
    return () => window.clearTimeout(id)
  }, [result, durationMs])

  return (
    <Dialog
      open={Boolean(result)}
      onClose={onDone}
      aria-labelledby="challenge-result-title"
      maxWidth={false}
      disablePortal
      slotProps={{
        root: {
          sx: {
            position: 'absolute',
            inset: 0,
          },
        },
        backdrop: {
          sx: { bgcolor: 'rgb(0 0 0 / 45%)', position: 'absolute' },
        },
        paper: {
          sx: {
            m: 2,
            px: { xs: 2, sm: 3 },
            py: 2,
            width: 'min(92%, 560px)',
            borderRadius: 4,
            bgcolor: '#5c2d6e',
            backgroundImage:
              'linear-gradient(180deg, #7a3d90 0%, #5c2d6e 55%, #40204d 100%)',
            border: '3px solid #2a1633',
            boxShadow: '0 18px 44px rgb(0 0 0 / 55%)',
            overflow: 'visible',
          },
        },
      }}
    >
      {result ? (
        <Stack
          direction="row"
          spacing={{ xs: 1.5, sm: 2.5 }}
          useFlexGap
          sx={{ alignItems: 'center', justifyContent: 'space-between' }}
        >
          <SideColumn
            name={result.winnerIsYou ? 'You' : result.winnerName}
            badge={result.bluffCaught ? 'CAUGHT!' : 'SAFE!'}
            badgeColor="#f5d76e"
            avatarImageId={result.winnerAvatarImageId}
          />

          <Stack spacing={1.25} useFlexGap sx={{ alignItems: 'center', flex: 1, minWidth: 0 }}>
            <Typography
              id="challenge-result-title"
              sx={{
                color: '#f6efe4',
                fontWeight: 800,
                letterSpacing: '0.04em',
                fontSize: { xs: '0.95rem', sm: '1.1rem' },
                textAlign: 'center',
                textShadow: '0 2px 0 rgb(0 0 0 / 35%)',
              }}
            >
              {challengeHeadline(result)}
            </Typography>

            <Stack
              direction="row"
              spacing={0.75}
              useFlexGap
              sx={{
                alignItems: 'center',
                justifyContent: 'center',
                flexWrap: 'wrap',
              }}
            >
              {result.cards.length === 0 ? (
                <Typography sx={{ color: 'rgb(246 239 228 / 70%)', fontSize: '0.8rem' }}>
                  No cards revealed
                </Typography>
              ) : (
                result.cards.map((card, index) => {
                  const faceUrl = theme.faceCardUrl(card.rank, card.suit)
                  return (
                    <Box
                      key={`${card.rank}-${card.suit}-${index}`}
                      className={faceUrl ? 'playing-card playing-card--art' : 'playing-card'}
                      sx={{
                        width: 52,
                        height: 72,
                        p: faceUrl ? 0 : 0.75,
                        minWidth: 0,
                        minHeight: 0,
                        borderRadius: faceUrl ? 0 : 1,
                        border: faceUrl ? 'none' : '2px solid #2a1633',
                        bgcolor: faceUrl ? 'transparent' : '#f6efe4',
                        boxShadow: faceUrl ? 'none' : '0 4px 10px rgb(0 0 0 / 35%)',
                        display: 'flex',
                        flexDirection: 'column',
                        alignItems: 'center',
                        justifyContent: 'center',
                        overflow: 'hidden',
                        position: 'relative',
                        ...(faceUrl
                          ? {
                              '&.playing-card': {
                                border: 'none',
                                boxShadow: 'none',
                                background: 'transparent',
                                padding: 0,
                              },
                            }
                          : null),
                      }}
                    >
                      {faceUrl ? (
                        <Box
                          component="img"
                          className="playing-card__art"
                          src={faceUrl}
                          alt=""
                          draggable={false}
                          sx={{ width: '100%', height: '100%', objectFit: 'cover' }}
                        />
                      ) : (
                        <>
                          <Typography component="span" sx={{ fontWeight: 800, fontSize: '0.95rem', lineHeight: 1 }}>
                            {formatRank(card.rank)}
                          </Typography>
                          <Typography component="span" sx={{ fontSize: '0.95rem', lineHeight: 1 }}>
                            {formatSuit(card.suit)}
                          </Typography>
                        </>
                      )}
                    </Box>
                  )
                })
              )}
            </Stack>
          </Stack>

          <SideColumn
            name={result.loserIsYou ? 'You' : result.loserName}
            badge={result.bluffCaught ? 'BUSTED!' : 'GOT TRICKED!'}
            badgeColor="#cfd8e6"
            avatarImageId={result.loserAvatarImageId}
          />
        </Stack>
      ) : null}
    </Dialog>
  )
}
