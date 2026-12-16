import {
  useEffect,
  useState,
  type CSSProperties,
  type FormEvent,
  type ReactNode,
} from 'react'
import Avatar from '@mui/material/Avatar'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Chip from '@mui/material/Chip'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import AccessTimeOutlinedIcon from '@mui/icons-material/AccessTimeOutlined'
import type { Actor, Game, PlayingCard } from '../../types'
import { getGameTheme, type GameThemeId } from '../../gameThemes'
import { avatarUrl } from '../../gameThemes'
import { useGameTheme } from '../../gameThemes/GameThemeProvider'
import FullscreenToggle from '../FullscreenToggle'
import MusicToggle from '../MusicToggle'
import { playPutCards } from '../../sounds/sfx'
import CardPile from './CardPile'
import DeclareRankPopup from './DeclareRankPopup'
import {
  PHONE_HAND_FAN,
  handFanHeight,
  handFanStyle,
  useHandFanMetrics,
} from './handFan'
import PlayerSeat from './PlayerSeat'
import { opponentSeatOffsets } from './seatLayout'

const RANKS = [
  'ACE',
  'TWO',
  'THREE',
  'FOUR',
  'FIVE',
  'SIX',
  'SEVEN',
  'EIGHT',
  'NINE',
  'TEN',
  'JACK',
  'QUEEN',
  'KING',
]

function actorKey(type: string, id: string) {
  return `${type}:${id}`
}

function formatRank(rank: string | null | undefined) {
  const map: Record<string, string> = {
    ACE: 'A',
    TWO: '2',
    THREE: '3',
    FOUR: '4',
    FIVE: '5',
    SIX: '6',
    SEVEN: '7',
    EIGHT: '8',
    NINE: '9',
    TEN: '10',
    JACK: 'J',
    QUEEN: 'Q',
    KING: 'K',
  }
  return (rank && map[rank]) || rank || ''
}

function formatSuit(suit: string) {
  const map: Record<string, string> = {
    SPADES: '♠',
    HEARTS: '♥',
    DIAMONDS: '♦',
    CLUBS: '♣',
  }
  return map[suit] || suit
}

function initials(name: string) {
  const parts = name.trim().split(/\s+/).filter(Boolean)
  if (parts.length === 0) return '?'
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase()
  return `${parts[0][0] ?? ''}${parts[1][0] ?? ''}`.toUpperCase()
}

/**
 * Countdown from server-reported remaining seconds using performance.now() —
 * immune to phone/PC clock skew vs absolute deadlines.
 * Falls back to absolute deadline only when the server omits remainingActionSeconds.
 */
function useActionCountdown(
  remainingActionSeconds: number | null | undefined,
  actionDeadlineAt: string | null | undefined,
  resetKey: string | number | null | undefined,
) {
  const [remainingSeconds, setRemainingSeconds] = useState<number | null>(null)

  useEffect(() => {
    if (remainingActionSeconds != null && !Number.isNaN(remainingActionSeconds)) {
      const initial = Math.max(0, remainingActionSeconds)
      const startedAt = performance.now()
      const tick = () => {
        const elapsed = (performance.now() - startedAt) / 1000
        setRemainingSeconds(Math.max(0, Math.ceil(initial - elapsed)))
      }
      tick()
      const id = window.setInterval(tick, 250)
      return () => window.clearInterval(id)
    }

    if (!actionDeadlineAt) {
      setRemainingSeconds(null)
      return undefined
    }
    const deadlineMs = Date.parse(actionDeadlineAt)
    if (Number.isNaN(deadlineMs)) {
      setRemainingSeconds(null)
      return undefined
    }
    const tick = () => {
      setRemainingSeconds(Math.max(0, Math.ceil((deadlineMs - Date.now()) / 1000)))
    }
    tick()
    const id = window.setInterval(tick, 250)
    return () => window.clearInterval(id)
  }, [remainingActionSeconds, actionDeadlineAt, resetKey])

  return remainingSeconds
}

export type GameTableProps = {
  game: Game
  hand: PlayingCard[]
  me: Actor | null
  watchOnly?: boolean
  pending: boolean
  themeId?: GameThemeId
  header?: ReactNode
  /** actorKey → short-lived chat line over that seat */
  speechByActor?: Record<string, string>
  onPlayCards?: (cards: PlayingCard[], declaredRank?: string) => void
  onPassTurn?: () => void
  onChallenge?: () => void
}

export default function GameTable({
  game,
  hand,
  me,
  watchOnly = false,
  pending,
  themeId,
  header,
  speechByActor,
  onPlayCards,
  onPassTurn,
  onChallenge,
}: GameTableProps) {
  const { themeId: preferredThemeId } = useGameTheme()
  const theme = getGameTheme(themeId ?? preferredThemeId)
  const myKey = me ? actorKey(me.type, me.id) : null
  const leadKey = game.lead ? actorKey(game.lead.actorType, game.lead.actorId) : null
  const currentKey = game.currentPlayer
    ? actorKey(game.currentPlayer.actorType, game.currentPlayer.actorId)
    : null
  const lastPlayKey = game.lastPlayActor
    ? actorKey(game.lastPlayActor.actorType, game.lastPlayActor.actorId)
    : null
  const pendingEmptyKey = game.pendingEmptyActor
    ? actorKey(game.pendingEmptyActor.actorType, game.pendingEmptyActor.actorId)
    : null
  const players = Array.isArray(game.players) ? game.players : []
  const seatedPlayer =
    myKey != null &&
    players.some(
      (player) =>
        actorKey(player.actorType, player.actorId) === myKey && player.status !== 'OUT',
    )
  // Seated players keep their hand visible during challenge reveal / game-over watch.
  // watchOnly only locks actions — it must not hide the fan.
  const seated = Boolean(seatedPlayer)
  const isSpectator = !seated
  const actionsLocked = watchOnly || isSpectator
  const isMyTurn = !actionsLocked && myKey != null && myKey === currentKey
  const isNewRound = game.roundStatus === 'NEW_ROUND'
  const canPass = isMyTurn && !isNewRound
  const showChallenge =
    !actionsLocked && !isNewRound && (game.pileCardCount ?? 0) > 0 && lastPlayKey != null
  const isLastPlayActor = myKey != null && lastPlayKey != null && myKey === lastPlayKey
  const canChallenge = showChallenge && !isLastPlayActor

  const selfPlayer =
    myKey != null
      ? players.find((player) => actorKey(player.actorType, player.actorId) === myKey)
      : null
  const opponents = players.filter(
    (player) => myKey == null || actorKey(player.actorType, player.actorId) !== myKey,
  )
  const seatOffsets = opponentSeatOffsets(opponents.length)
  const lastPlayPlayer =
    lastPlayKey != null
      ? players.find((player) => actorKey(player.actorType, player.actorId) === lastPlayKey)
      : null
  const lastPlayLabel =
    lastPlayPlayer?.displayName ||
    (game.lastPlayActor
      ? `${game.lastPlayActor.actorType}:${game.lastPlayActor.actorId}`
      : '')
  const lastPlayPortrait = avatarUrl(lastPlayPlayer?.avatarImageId)

  const [selected, setSelected] = useState<number[]>([])
  const [declaredRank, setDeclaredRank] = useState<string | null>(game.declaredRank || null)
  const [declareOpen, setDeclareOpen] = useState(false)
  const remainingSeconds = useActionCountdown(
    game.remainingActionSeconds,
    game.actionDeadlineAt,
    `${game.revision ?? ''}:${game.actionDeadlineAt ?? ''}:${game.remainingActionSeconds ?? ''}`,
  )

  const fanMetrics = useHandFanMetrics()
  const ranksInHand = RANKS.filter((rank) => hand.some((card) => card.rank === rank))
  const sortedHand = hand
    .map((card, index) => ({ card, index }))
    .sort((a, b) => {
      const rankDiff = RANKS.indexOf(a.card.rank) - RANKS.indexOf(b.card.rank)
      if (rankDiff !== 0) return rankDiff
      return a.card.suit.localeCompare(b.card.suit)
    })
  const canSelectCards = isMyTurn && !pending
  const showPlayActions = isMyTurn
  const fanCardWidth = fanMetrics.cardWidth
  const fanCardHeight = Math.round(fanCardWidth * 1.38)
  const phoneLayout = fanMetrics === PHONE_HAND_FAN

  useEffect(() => {
    setSelected([])
    setDeclareOpen(false)
    if (game.declaredRank) {
      setDeclaredRank(game.declaredRank)
    } else {
      setDeclaredRank(null)
    }
  }, [game.revision, game.declaredRank, hand])

  useEffect(() => {
    if (!isMyTurn) {
      setSelected([])
      setDeclareOpen(false)
    }
  }, [isMyTurn])

  function cardKey(card: PlayingCard, index: number) {
    return `${card.rank}-${card.suit}-${index}`
  }

  function toggleCard(index: number) {
    if (!canSelectCards) {
      return
    }
    setSelected((prev) => {
      if (prev.includes(index)) {
        return prev.filter((i) => i !== index)
      }
      if (prev.length >= 4) {
        return prev
      }
      return [...prev, index]
    })
  }

  function playSelectedCards(rank?: string) {
    if (!isMyTurn || selected.length === 0 || pending) {
      return
    }
    const cards = selected.map((index) => hand[index]).filter(Boolean)
    if (cards.length === 0) {
      return
    }
    playPutCards()
    onPlayCards?.(cards, isNewRound ? rank : undefined)
  }

  function openDeclarePopup() {
    if (!isMyTurn || pending || selected.length === 0) {
      return
    }
    setDeclareOpen(true)
  }

  function submitPlay(event: FormEvent) {
    event.preventDefault()
    if (isNewRound) {
      openDeclarePopup()
      return
    }
    playSelectedCards()
  }

  const cssVars = {
    '--gt-ambient': theme.ambient,
    '--gt-accent': theme.accent,
    '--gt-name-plate': theme.namePlate,
    '--gt-panel': theme.panel,
    '--gt-panel-border': theme.panelBorder,
    '--gt-text': theme.text,
    '--gt-muted': theme.muted,
    '--gt-bg': theme.gameBackgroundUrl ? `url(${theme.gameBackgroundUrl})` : 'none',
  } as CSSProperties

  const panelChipSx = {
    bgcolor: 'var(--gt-panel)',
    color: 'var(--gt-text)',
    border: '1px solid var(--gt-panel-border)',
    fontWeight: 800,
    boxShadow: '0 4px 12px rgb(0 0 0 / 35%)',
  }

  return (
    <Box className="game-table" style={cssVars} data-theme={theme.id}>
      {header ? <Box className="game-table__header">{header}</Box> : null}
      <Box className="game-table__top-right">
        {remainingSeconds != null ? (
          <Chip
            className={
              remainingSeconds <= 5
                ? 'game-table__timer game-table__timer--urgent'
                : 'game-table__timer'
            }
            icon={<AccessTimeOutlinedIcon />}
            label={`${remainingSeconds}s`}
            aria-live="polite"
            sx={{
              ...panelChipSx,
              position: 'relative',
              top: 'auto',
              right: 'auto',
              zIndex: 'auto',
              '& .MuiChip-icon': {
                color: remainingSeconds <= 5 ? '#ffd0d0' : 'var(--gt-text)',
              },
              ...(remainingSeconds <= 5
                ? { borderColor: '#e07070', color: '#ffd0d0' }
                : null),
            }}
          />
        ) : null}
        <MusicToggle size="small" />
        <FullscreenToggle size="small" />
      </Box>

      <Box className="game-table__center">
        <CardPile
          count={game.pileCardCount ?? 0}
          lastPlayCount={game.lastPlayCardCount}
          theme={theme}
        />
        <Box
          className="game-table__claim"
          aria-label={
            game.declaredRank
              ? `Current claim ${formatRank(game.declaredRank)}${
                  lastPlayLabel ? ` by ${lastPlayLabel}` : ''
                }`
              : 'No current claim'
          }
        >
          {lastPlayPlayer || game.lastPlayActor ? (
            <Avatar
              className="game-table__claim-avatar"
              src={lastPlayPortrait || undefined}
              alt=""
              title={lastPlayLabel || 'Last player'}
              sx={{
                width: 30,
                height: 30,
                fontSize: '0.72rem',
                fontWeight: 800,
                bgcolor: '#2f6b3a',
                backgroundImage: lastPlayPortrait
                  ? 'none'
                  : 'linear-gradient(160deg, #6ea86a, #2f6b3a)',
                border: '2px solid var(--gt-accent)',
                color: '#f6f1e7',
                '& img': { imageRendering: 'pixelated', objectFit: 'cover' },
              }}
            >
              {lastPlayPortrait ? null : initials(lastPlayLabel || '?')}
            </Avatar>
          ) : null}
          <Typography className="game-table__claim-rank" component="span">
            {game.declaredRank ? formatRank(game.declaredRank) : '—'}
          </Typography>
        </Box>
      </Box>

      <Box className="game-table__stage" aria-label="Game table">
        <Box className="game-table__arena">
          {opponents.map((player, index) => {
            const key = actorKey(player.actorType, player.actorId)
            return (
              <PlayerSeat
                key={key}
                player={player}
                offset={seatOffsets[index]}
                isTurn={currentKey === key}
                isLead={leadKey === key}
                isPendingOut={pendingEmptyKey === key}
                cardBackUrl={theme.cardBackUrls[0]}
                speech={speechByActor?.[key] || null}
                speechSide="below"
              />
            )
          })}
        </Box>

        <DeclareRankPopup
          open={declareOpen && isNewRound && isMyTurn && !actionsLocked}
          ranks={ranksInHand}
          selectedRank={declaredRank}
          formatRank={formatRank}
          onSelect={(rank) => {
            setDeclaredRank(rank)
            setDeclareOpen(false)
            playSelectedCards(rank)
          }}
          onClose={() => setDeclareOpen(false)}
        />

        {!seated ? null : (
          <Box className="game-table__controls">
            <Box className="game-table__hand-band">
              <Box className="hand hand--table hand--fan">
                {hand.length === 0 ? (
                  <Typography className="game-table__empty-hand" color="inherit">
                    No cards left.
                  </Typography>
                ) : (
                  <Box
                    component="ul"
                    className="hand__cards hand__cards--fan"
                    sx={{
                      width: fanMetrics.handMaxWidth,
                      height: handFanHeight(sortedHand.length, fanMetrics),
                    }}
                  >
                    {sortedHand.map(({ card, index }, fanIndex) => {
                      const active = canSelectCards && selected.includes(index)
                      const faceUrl = theme.faceCardUrl(card.rank, card.suit)
                      const fan = handFanStyle(fanIndex, sortedHand.length, active, fanMetrics)
                      const cardFace = faceUrl ? (
                        <Box
                          component="img"
                          className="playing-card__art"
                          src={faceUrl}
                          alt=""
                          draggable={false}
                          sx={{ width: fanCardWidth, height: 'auto' }}
                        />
                      ) : (
                        <>
                          <Typography component="span" className="playing-card__rank">
                            {formatRank(card.rank)}
                          </Typography>
                          <Typography component="span" className="playing-card__suit">
                            {formatSuit(card.suit)}
                          </Typography>
                        </>
                      )
                      const cardClass = [
                        'playing-card',
                        'playing-card--fan',
                        faceUrl ? 'playing-card--art' : '',
                        active ? 'playing-card--selected' : '',
                        canSelectCards ? '' : 'playing-card--static',
                      ]
                        .filter(Boolean)
                        .join(' ')
                      const cardSx = {
                        minWidth: faceUrl ? fanCardWidth : 44,
                        minHeight: faceUrl ? fanCardHeight : 62,
                        p: faceUrl ? 0 : 0.75,
                        display: 'grid',
                        placeItems: 'center',
                        textTransform: 'none' as const,
                        lineHeight: 1.1,
                        overflow: 'visible',
                        cursor: canSelectCards ? 'pointer' : 'default',
                        position: 'absolute' as const,
                        left: '50%',
                        bottom: fan.bottom,
                        marginLeft: `-${fanCardWidth / 2}px`,
                        transform: fan.transform,
                        transformOrigin: 'bottom center',
                        zIndex: fan.zIndex,
                        transition: 'transform 120ms ease, bottom 120ms ease',
                      }
                      return (
                        <Box
                          component="li"
                          key={cardKey(card, index)}
                          className="hand__fan-slot"
                          sx={{ listStyle: 'none' }}
                        >
                          {canSelectCards ? (
                            <Button
                              type="button"
                              className={cardClass}
                              disabled={pending}
                              onClick={() => toggleCard(index)}
                              aria-label={`${formatRank(card.rank)} of ${card.suit.toLowerCase()}`}
                              sx={cardSx}
                            >
                              {cardFace}
                            </Button>
                          ) : (
                            <Box
                              className={cardClass}
                              aria-label={`${formatRank(card.rank)} of ${card.suit.toLowerCase()}`}
                              sx={cardSx}
                            >
                              {cardFace}
                            </Box>
                          )}
                        </Box>
                      )
                    })}
                  </Box>
                )}
              </Box>

              {/* After hand in DOM (clickable); pulled up on Y so pills sit on card tops. */}
              {showPlayActions || showChallenge ? (
                <Stack
                  component="form"
                  className="game-table__actions"
                  direction="row"
                  spacing={1}
                  useFlexGap
                  onSubmit={submitPlay}
                >
                  <Stack direction="row" spacing={0.75} useFlexGap className="game-table__buttons">
                    {showChallenge ? (
                      <Button
                        type="button"
                        size="small"
                        variant="contained"
                        disabled={pending || !canChallenge}
                        title={isLastPlayActor ? 'Cannot challenge your own play' : undefined}
                        onClick={() => onChallenge?.()}
                        sx={{
                          borderRadius: 999,
                          bgcolor: '#6b3fa0',
                          fontWeight: 800,
                          minWidth: 64,
                          minHeight: 28,
                          px: 1.25,
                          py: 0.25,
                          fontSize: '0.78rem',
                          lineHeight: 1.2,
                        }}
                      >
                        Open
                      </Button>
                    ) : null}
                    {showPlayActions ? (
                      isNewRound ? (
                        <Button
                          type="button"
                          size="small"
                          variant="contained"
                          disabled={pending || selected.length === 0 || hand.length === 0}
                          onClick={openDeclarePopup}
                          sx={{
                            borderRadius: 999,
                            bgcolor: '#2f8f5b',
                            fontWeight: 800,
                            minWidth: 72,
                            minHeight: 28,
                            px: 1.5,
                            py: 0.25,
                            fontSize: '0.78rem',
                            lineHeight: 1.2,
                          }}
                        >
                          {pending ? '…' : 'Bluff'}
                        </Button>
                      ) : (
                        <Button
                          type="submit"
                          size="small"
                          variant="contained"
                          disabled={pending || selected.length === 0 || hand.length === 0}
                          sx={{
                            borderRadius: 999,
                            bgcolor: '#6b3fa0',
                            fontWeight: 800,
                            minWidth: 72,
                            minHeight: 28,
                            px: 1.5,
                            py: 0.25,
                            fontSize: '0.78rem',
                            lineHeight: 1.2,
                          }}
                        >
                          {pending ? '…' : selected.length ? `Play ${selected.length}` : 'Play'}
                        </Button>
                      )
                    ) : null}
                    {canPass ? (
                      <Button
                        type="button"
                        size="small"
                        variant="contained"
                        disabled={pending}
                        onClick={() => onPassTurn?.()}
                        sx={{
                          borderRadius: 999,
                          bgcolor: '#2f6f9f',
                          fontWeight: 800,
                          minWidth: 64,
                          minHeight: 28,
                          px: 1.25,
                          py: 0.25,
                          fontSize: '0.78rem',
                          lineHeight: 1.2,
                        }}
                      >
                        Pass
                      </Button>
                    ) : null}
                  </Stack>
                </Stack>
              ) : null}
            </Box>
          </Box>
        )}
      </Box>

      {selfPlayer ? (
        <Box className="game-table__self">
          <PlayerSeat
            player={selfPlayer}
            isSelf
            isTurn={myKey === currentKey}
            isLead={myKey === leadKey}
            isPendingOut={myKey === pendingEmptyKey}
            size={phoneLayout ? 'normal' : 'large'}
            className="player-seat--docked"
            cardBackUrl={theme.cardBackUrls[0]}
            speech={myKey ? speechByActor?.[myKey] || null : null}
            trailing={
              isSpectator
                ? null
                : game.declaredRank && !isNewRound ? (
                    <Typography
                      variant="caption"
                      sx={{ color: 'var(--gt-muted)', fontWeight: 700, whiteSpace: 'nowrap' }}
                    >
                      Claiming {formatRank(game.declaredRank)}
                    </Typography>
                  ) : null
            }
          />
        </Box>
      ) : null}
    </Box>
  )
}
