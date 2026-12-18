import { useEffect, useLayoutEffect, useRef, useState, type ReactNode } from 'react'
import Avatar from '@mui/material/Avatar'
import Box from '@mui/material/Box'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import WorkspacePremiumIcon from '@mui/icons-material/WorkspacePremium'
import SpeechBubble from '../../../components/SpeechBubble'
import { usePresenceOnline } from '../../../hooks/usePresenceOnline'
import { avatarUrl } from '../../../themes'
import { initials } from '../../../lib/initials'
import type { GamePlayer } from '../../../types'
import { useIsPhoneLayout } from './handFan'
import type { SeatOffset } from './seatLayout'

type BubbleAlign = 'left' | 'right' | 'center'

type BubblePlacement =
  | { mode: 'stack'; side: 'above' | 'below'; align: BubbleAlign }
  | { mode: 'beside'; side: 'left' | 'right' }

/** Visual half of the viewport (works with portrait CSS-rotate). */
function alignFromViewport(el: HTMLElement | null): BubbleAlign {
  if (!el) return 'center'
  const rect = el.getBoundingClientRect()
  const mid = (rect.left + rect.right) / 2
  const viewMid = window.innerWidth / 2
  if (Math.abs(mid - viewMid) < 48) return 'center'
  return mid < viewMid ? 'left' : 'right'
}

/**
 * Phone opponents: park the bubble beside the seat (not down into the pile).
 * Left seat opens right; right seat opens left; middle/top opens right.
 */
function phoneOpponentPlacement(offset: SeatOffset | undefined): BubblePlacement | null {
  if (!offset?.left) return null
  const leftPct = Number.parseFloat(offset.left)
  if (Number.isNaN(leftPct)) return null
  // Top / middle of the arc → open right, not down into the cards.
  if (Math.abs(leftPct - 50) < 10) {
    return { mode: 'beside', side: 'right' }
  }
  // Left player → open right; right player → open left.
  return { mode: 'beside', side: leftPct < 50 ? 'right' : 'left' }
}

const DEFAULT_TURN_SECONDS = 30
/** Self claim dialog: brief toast, then hide (matches chat speech). */
const SELF_CLAIM_MS = 3000

export type ClaimBubbleInfo = {
  count: number
  rankLabel: string
  /** Red or blue chip fill (picked randomly per claim). */
  chipColor?: string
}

const CLAIM_CHIP_RED = '#c62828'
const CLAIM_CHIP_BLUE = '#1e4f8c'

/** Stable random red/blue for a claim (seed so it doesn’t flicker each render). */
export function claimRankChipColor(seed: string | number | null | undefined): string {
  const text = String(seed ?? '')
  let hash = 0
  for (let i = 0; i < text.length; i += 1) {
    hash = (hash * 31 + text.charCodeAt(i)) | 0
  }
  return (hash & 1) === 0 ? CLAIM_CHIP_RED : CLAIM_CHIP_BLUE
}

type PlayerSeatProps = {
  player: GamePlayer
  offset?: SeatOffset
  isSelf?: boolean
  isTurn?: boolean
  isLead?: boolean
  isPendingOut?: boolean
  size?: 'normal' | 'large'
  className?: string
  /** Face-down card art used under the hand-count / claim number. */
  cardBackUrl?: string | null
  /** Prefix for the count badge (e.g. "+" for cards just played). */
  countPrefix?: string
  /** When set with countPrefix, center of overlay card shows this rank (not +count). */
  claimRankLabel?: string | null
  /** Persistent claim dialog near this seat (from game state, not feed). */
  claimBubble?: ClaimBubbleInfo | null
  /** Seconds left on this player's turn; draws a clock ring when isTurn. */
  turnSecondsLeft?: number | null
  turnSecondsTotal?: number
  /** Short-lived chat line shown near the seat. */
  speech?: string | null
  /** Bubble opens away from the table edge so it is not clipped. */
  speechSide?: 'above' | 'below'
  /** Extra control rendered to the right of the seat (e.g. Declare). */
  trailing?: ReactNode
}

/** Yellow pie wedge over the avatar face (remaining time), not a thin outer ring. */
function TurnClockPie({
  secondsLeft,
  secondsTotal,
}: {
  secondsLeft: number
  secondsTotal: number
}) {
  const total = Math.max(1, secondsTotal)
  const ratio = Math.max(0, Math.min(1, secondsLeft / total))
  const pct = ratio * 100
  const urgent = secondsLeft <= 5
  // Soft in the center, brighter toward the rim (outward glow).
  const disc = urgent
    ? 'radial-gradient(circle, rgb(255 90 90 / 25%) 0%, rgb(255 60 60 / 70%) 55%, rgb(255 40 40 / 95%) 100%)'
    : 'radial-gradient(circle, rgb(255 230 90 / 28%) 0%, rgb(255 210 40 / 75%) 55%, rgb(255 190 0 / 98%) 100%)'
  const pieMask = `conic-gradient(#000 0 ${pct}%, transparent ${pct}% 100%)`
  return (
    <Box
      aria-hidden
      sx={{
        position: 'absolute',
        inset: 0,
        zIndex: 4,
        borderRadius: '50%',
        pointerEvents: 'none',
        background: disc,
        WebkitMaskImage: pieMask,
        maskImage: pieMask,
        boxShadow: urgent
          ? '0 0 14px rgb(255 70 70 / 55%)'
          : '0 0 16px rgb(255 200 40 / 60%)',
      }}
    />
  )
}

export default function PlayerSeat({
  player,
  offset,
  isSelf = false,
  isTurn = false,
  isLead = false,
  isPendingOut = false,
  size = 'normal',
  className = '',
  cardBackUrl,
  countPrefix = '',
  claimRankLabel = null,
  claimBubble = null,
  turnSecondsLeft = null,
  turnSecondsTotal = DEFAULT_TURN_SECONDS,
  speech,
  speechSide = 'above',
  trailing,
}: PlayerSeatProps) {
  const isPhone = useIsPhoneLayout()
  const avatarWrapRef = useRef<HTMLDivElement | null>(null)
  const [bubbleAlign, setBubbleAlign] = useState<BubbleAlign>('center')
  const [selfClaimVisible, setSelfClaimVisible] = useState(false)
  const label = player.displayName || `${player.actorType}:${player.actorId}`
  const portrait = avatarUrl(player.avatarImageId)
  const playedCount = player.cardCount ?? 0
  const overlayClaim = Boolean(countPrefix) && Boolean(claimRankLabel)
  const centerText = overlayClaim ? claimRankLabel! : `${countPrefix}${playedCount}`
  const claimKey =
    claimBubble && claimBubble.count > 0
      ? `${claimBubble.count}:${claimBubble.rankLabel}:${claimBubble.chipColor ?? ''}`
      : null
  // Personal seat: claim toast is ephemeral; opponents keep it while the claim is live.
  const visibleClaim =
    claimKey && (!isSelf || selfClaimVisible) ? claimBubble : null
  const out = player.status === 'OUT'
  const disconnected = player.status === 'DISCONNECTED'
  const online = usePresenceOnline(!disconnected)
  const statusLabel = out
    ? 'Out'
    : !online
      ? 'Disconnected'
      : isPendingOut
        ? 'Pending out'
        : isTurn
          ? 'Turn'
          : null
  const borderColor = online ? '#3ecf6a' : '#e04545'
  const avatarPx = size === 'large' ? 76 : 56
  const countW = size === 'large' ? 40 : isPhone ? 28 : 32
  const countH = size === 'large' ? 56 : isPhone ? 40 : 44
  const classes = [
    'player-seat',
    isSelf ? 'player-seat--self' : '',
    isTurn ? 'player-seat--turn' : '',
    isLead ? 'player-seat--lead' : '',
    out ? 'player-seat--out' : '',
    online ? 'player-seat--online' : 'player-seat--offline',
    size === 'large' ? 'player-seat--large' : '',
    isPhone ? 'player-seat--phone' : '',
    className,
  ]
    .filter(Boolean)
    .join(' ')

  const overlayCount = Boolean(countPrefix)
  const overlayW = isPhone ? 22 : 26
  const overlayH = isPhone ? 30 : 36
  const showTurnRing = isTurn && turnSecondsLeft != null
  const showBubble = Boolean(visibleClaim?.count) || Boolean(speech)
  const phoneBeside =
    isPhone && !isSelf && speechSide === 'below' ? phoneOpponentPlacement(offset) : null
  const compactBubble = Boolean(phoneBeside) || (isPhone && !isSelf)

  useEffect(() => {
    if (!isSelf) {
      setSelfClaimVisible(false)
      return
    }
    if (!claimKey) {
      setSelfClaimVisible(false)
      return
    }
    setSelfClaimVisible(true)
    const timer = window.setTimeout(() => setSelfClaimVisible(false), SELF_CLAIM_MS)
    return () => window.clearTimeout(timer)
  }, [isSelf, claimKey])

  useLayoutEffect(() => {
    if (phoneBeside) return
    const el = avatarWrapRef.current
    if (!el) return
    const sync = () => setBubbleAlign(alignFromViewport(el))
    sync()
    const ro = typeof ResizeObserver !== 'undefined' ? new ResizeObserver(sync) : null
    ro?.observe(el)
    window.addEventListener('resize', sync)
    window.addEventListener('orientationchange', sync)
    return () => {
      ro?.disconnect()
      window.removeEventListener('resize', sync)
      window.removeEventListener('orientationchange', sync)
    }
  }, [offset?.left, offset?.top, showBubble, isPhone, phoneBeside])

  const bubbleWrapSx = phoneBeside
    ? {
        position: 'absolute' as const,
        zIndex: 12,
        width: 'max-content' as const,
        maxWidth: 168,
        overflow: 'visible' as const,
        display: 'flex',
        top: '50%',
        ...(phoneBeside.side === 'right'
          ? { left: '100%', transform: 'translate(6px, -50%)', justifyContent: 'flex-start' }
          : { right: '100%', transform: 'translate(-6px, -50%)', justifyContent: 'flex-end' }),
      }
    : {
        position: 'absolute' as const,
        zIndex: 12,
        width: 'max-content' as const,
        maxWidth: size === 'large' ? 320 : isPhone ? 200 : 280,
        overflow: 'visible' as const,
        display: 'flex',
        ...(bubbleAlign === 'left'
          ? { left: '50%', transform: 'translateX(-24px)', justifyContent: 'flex-start' }
          : bubbleAlign === 'right'
            ? { right: '50%', transform: 'translateX(24px)', justifyContent: 'flex-end' }
            : { left: '50%', transform: 'translateX(-50%)', justifyContent: 'center' }),
        ...(speechSide === 'below'
          ? { top: 'calc(100% + 10px)' }
          : { bottom: '100%', mb: 0.25 }),
      }

  const bubbleTail = phoneBeside
    ? phoneBeside.side === 'right'
      ? ('left' as const)
      : ('right' as const)
    : speechSide === 'below'
      ? ('top' as const)
      : ('bottom' as const)

  const bubbleTailAlign = phoneBeside ? ('center' as const) : bubbleAlign

  const countBadge = (
    <Box
      className={overlayCount ? 'player-seat__count player-seat__count--overlay' : 'player-seat__count'}
      title={
        overlayClaim
          ? `Claiming ${claimRankLabel}, +${playedCount} played`
          : overlayCount
            ? 'Cards just played'
            : 'Cards in hand'
      }
      aria-label={
        overlayClaim
          ? `Claim ${claimRankLabel}, ${playedCount} cards played`
          : overlayCount
            ? `+${playedCount} cards played`
            : `${playedCount} cards in hand`
      }
      sx={{
        position: overlayCount ? 'absolute' : 'relative',
        ...(overlayCount
          ? {
              top: -12,
              right: -12,
              zIndex: 8,
              width: overlayW,
              height: overlayH,
            }
          : {
              width: countW,
              height: countH,
              flexShrink: 0,
            }),
        borderRadius: 0,
        overflow: 'visible',
        border: cardBackUrl ? 'none' : '2px solid #0d2a4d',
        boxShadow: cardBackUrl
          ? '0 2px 6px rgb(0 0 0 / 45%)'
          : '0 2px 0 rgb(0 0 0 / 40%)',
        bgcolor: cardBackUrl ? 'transparent' : '#1e4f8c',
        pointerEvents: 'none',
      }}
    >
      <Box
        sx={{
          position: 'absolute',
          inset: 0,
          overflow: 'hidden',
          borderRadius: 0,
        }}
      >
        {cardBackUrl ? (
          <Box
            component="img"
            src={cardBackUrl}
            alt=""
            draggable={false}
            sx={{
              position: 'absolute',
              inset: 0,
              width: '100%',
              height: '100%',
              objectFit: 'contain',
              imageRendering: 'pixelated',
              pointerEvents: 'none',
            }}
          />
        ) : null}
        <Typography
          component="span"
          sx={{
            position: 'absolute',
            inset: 0,
            zIndex: 1,
            display: 'grid',
            placeItems: 'center',
            fontWeight: 900,
            fontSize: overlayCount
              ? isPhone
                ? '0.55rem'
                : '0.62rem'
              : size === 'large'
                ? '1rem'
                : isPhone
                  ? '0.75rem'
                  : '0.85rem',
            lineHeight: 1,
            color: '#f6efe4',
            textShadow:
              '0 1px 0 rgb(0 0 0 / 85%), 0 0 6px rgb(0 0 0 / 75%), 0 0 2px rgb(0 0 0 / 90%)',
          }}
        >
          {centerText}
        </Typography>
      </Box>
      {overlayClaim ? (
        <Box
          sx={{
            position: 'absolute',
            top: -6,
            right: -8,
            zIndex: 2,
            minWidth: 18,
            height: 16,
            px: 0.35,
            borderRadius: 999,
            bgcolor: '#1a1210',
            border: '1.5px solid #f6efe4',
            display: 'grid',
            placeItems: 'center',
            boxShadow: '0 2px 4px rgb(0 0 0 / 45%)',
          }}
        >
          <Typography
            component="span"
            sx={{
              fontSize: '0.55rem',
              fontWeight: 900,
              lineHeight: 1,
              color: '#f6efe4',
            }}
          >
            +{playedCount}
          </Typography>
        </Box>
      ) : null}
    </Box>
  )

  const claimDialog =
    visibleClaim && visibleClaim.count > 0 ? (
      <SpeechBubble
        large={size === 'large' && !compactBubble}
        compact={compactBubble}
        tail={bubbleTail}
        tailAlign={bubbleTailAlign}
        maxWidth={compactBubble ? 168 : size === 'large' ? 320 : 280}
      >
        <Box component="span">
          Bluff of {visibleClaim.count}
        </Box>
        <Box
          component="span"
          sx={{
            display: 'inline-grid',
            placeItems: 'center',
            minWidth: compactBubble ? 18 : 24,
            height: compactBubble ? 18 : 24,
            px: compactBubble ? 0.35 : 0.55,
            borderRadius: 0.6,
            bgcolor: visibleClaim.chipColor || CLAIM_CHIP_RED,
            color: '#fff',
            fontWeight: 900,
            fontSize: compactBubble
              ? '0.62rem'
              : visibleClaim.rankLabel.length > 1
                ? '0.7rem'
                : '0.8rem',
            lineHeight: 1,
            boxShadow: '0 1px 0 rgb(0 0 0 / 35%)',
          }}
        >
          {visibleClaim.rankLabel}
        </Box>
      </SpeechBubble>
    ) : null

  return (
    <Stack
      className={classes}
      direction={isPhone ? 'column' : 'row'}
      spacing={isPhone ? 0.35 : 1}
      useFlexGap
      data-self={isSelf || undefined}
      data-online={online ? 'true' : 'false'}
      aria-current={isTurn ? 'true' : undefined}
      sx={{
        position: offset ? 'absolute' : 'relative',
        left: offset?.left,
        top: offset?.top,
        transform: offset ? 'translate(-50%, -50%)' : 'none',
        zIndex: 3,
        opacity: out ? 0.55 : 1,
        alignItems: 'center',
      }}
    >
      {overlayCount ? null : countBadge}
      <Box
        ref={avatarWrapRef}
        className="player-seat__avatar-wrap"
        sx={{
          position: 'relative',
          width: avatarPx,
          height: avatarPx,
          flexShrink: 0,
          mb: 1.25,
        }}
      >
        {overlayCount ? countBadge : null}
        {claimDialog ? (
          <Box sx={bubbleWrapSx}>{claimDialog}</Box>
        ) : speech ? (
          <Box sx={bubbleWrapSx}>
            <SpeechBubble
              text={speech}
              large={size === 'large' && !compactBubble}
              compact={compactBubble}
              tail={bubbleTail}
              tailAlign={bubbleTailAlign}
              maxWidth={compactBubble ? 168 : size === 'large' ? 320 : 280}
            />
          </Box>
        ) : null}
        {isLead ? (
          <WorkspacePremiumIcon
            titleAccess="Lead"
            sx={{
              position: 'absolute',
              left: '50%',
              top: size === 'large' ? -16 : -14,
              zIndex: 3,
              transform: 'translateX(-50%)',
              fontSize: size === 'large' ? 24 : 20,
              color: '#f0c14a',
              filter: 'drop-shadow(0 1px 2px rgb(0 0 0 / 65%))',
              pointerEvents: 'none',
            }}
          />
        ) : null}
        {showTurnRing ? (
          <TurnClockPie
            secondsLeft={turnSecondsLeft!}
            secondsTotal={turnSecondsTotal}
          />
        ) : null}
        <Avatar
          className="player-seat__avatar"
          src={portrait || undefined}
          alt=""
          sx={{
            width: avatarPx,
            height: avatarPx,
            fontWeight: 800,
            fontSize: size === 'large' ? '1.15rem' : '0.95rem',
            bgcolor: isSelf ? '#8a5a12' : '#2f6b3a',
            backgroundImage: portrait
              ? 'none'
              : isSelf
                ? 'linear-gradient(160deg, #d4a84b, #8a5a12)'
                : 'linear-gradient(160deg, #6ea86a, #2f6b3a)',
            border: `${size === 'large' ? 4 : 3}px solid ${borderColor}`,
            boxShadow: `0 0 0 2px ${online ? 'rgb(62 207 106 / 25%)' : 'rgb(224 69 69 / 30%)'}, 0 4px 10px rgb(0 0 0 / 40%)`,
            color: '#f6f1e7',
            '& img': {
              imageRendering: 'pixelated',
              objectFit: 'cover',
            },
          }}
        >
          {portrait ? null : initials(label)}
        </Avatar>
        <Typography
          component="div"
          noWrap
          title={label}
          sx={{
            position: 'absolute',
            left: '50%',
            bottom: -5,
            // Above the yellow pie fill so the name stays readable.
            zIndex: 6,
            transform: 'translateX(-50%)',
            px: size === 'large' ? 0.9 : 0.65,
            py: 0.2,
            minWidth: size === 'large' ? 48 : 36,
            // Wide enough for names like "Dimitri" / "Sofia" without ellipsis.
            maxWidth: size === 'large' ? 120 : isPhone ? 96 : 108,
            borderRadius: 0.6,
            bgcolor: 'var(--gt-name-plate)',
            fontSize: size === 'large' ? '0.78rem' : isPhone ? '0.62rem' : '0.68rem',
            fontWeight: 700,
            textAlign: 'center',
            boxShadow: '0 2px 0 rgb(0 0 0 / 35%)',
            color: 'var(--gt-text)',
            lineHeight: 1.15,
          }}
        >
          {label}
        </Typography>
        {statusLabel && statusLabel !== 'Turn' ? (
          <Typography
            component="div"
            noWrap
            sx={{
              position: 'absolute',
              left: '50%',
              bottom: -22,
              zIndex: 6,
              transform: 'translateX(-50%)',
              px: 0.75,
              py: 0.15,
              borderRadius: 0.5,
              bgcolor: 'rgb(246 239 228 / 88%)',
              color: '#5a4030',
              fontSize: '0.6rem',
              fontWeight: 700,
              whiteSpace: 'nowrap',
            }}
          >
            {statusLabel}
          </Typography>
        ) : null}
      </Box>
      {trailing ? <Box sx={{ ml: 0.5 }}>{trailing}</Box> : null}
    </Stack>
  )
}
