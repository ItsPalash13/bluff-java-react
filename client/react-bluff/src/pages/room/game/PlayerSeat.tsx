import type { ReactNode } from 'react'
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

type PlayerSeatProps = {
  player: GamePlayer
  offset?: SeatOffset
  isSelf?: boolean
  isTurn?: boolean
  isLead?: boolean
  isPendingOut?: boolean
  size?: 'normal' | 'large'
  className?: string
  /** Face-down card art used under the hand-count number. */
  cardBackUrl?: string | null
  /** Prefix for the count badge (e.g. "+" for cards just played). */
  countPrefix?: string
  /** Short-lived chat line shown near the seat. */
  speech?: string | null
  /** Bubble opens away from the table edge so it is not clipped. */
  speechSide?: 'above' | 'below'
  /** Extra control rendered to the right of the seat (e.g. Declare). */
  trailing?: ReactNode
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
  speech,
  speechSide = 'above',
  trailing,
}: PlayerSeatProps) {
  const isPhone = useIsPhoneLayout()
  const label = player.displayName || `${player.actorType}:${player.actorId}`
  const portrait = avatarUrl(player.avatarImageId)
  const countText = `${countPrefix}${player.cardCount ?? 0}`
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
  const countBadge = (
    <Box
      className={overlayCount ? 'player-seat__count player-seat__count--overlay' : 'player-seat__count'}
      title={overlayCount ? 'Cards just played' : 'Cards in hand'}
      aria-label={
        overlayCount
          ? `${countText} cards played`
          : `${player.cardCount ?? 0} cards in hand`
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
        overflow: 'hidden',
        border: cardBackUrl ? 'none' : '2px solid #0d2a4d',
        boxShadow: cardBackUrl
          ? '0 2px 6px rgb(0 0 0 / 45%)'
          : '0 2px 0 rgb(0 0 0 / 40%)',
        bgcolor: cardBackUrl ? 'transparent' : '#1e4f8c',
        pointerEvents: 'none',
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
        {countText}
      </Typography>
    </Box>
  )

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
        {speech ? (
          <Box
            sx={{
              position: 'absolute',
              left: '50%',
              zIndex: 12,
              width: 'max-content',
              maxWidth: size === 'large' ? 280 : 220,
              transform: 'translateX(-50%)',
              display: 'flex',
              justifyContent: 'center',
              ...(speechSide === 'below'
                ? {
                    // Sit under name plate, centered on the avatar
                    top: 'calc(100% + 10px)',
                  }
                : {
                    bottom: '100%',
                    mb: 0.25,
                  }),
            }}
          >
            <SpeechBubble
              text={speech}
              large={size === 'large'}
              tail={speechSide === 'below' ? 'top' : 'bottom'}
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
            zIndex: 2,
            transform: 'translateX(-50%)',
            px: size === 'large' ? 0.85 : 0.55,
            py: 0.15,
            minWidth: size === 'large' ? 40 : 28,
            maxWidth: size === 'large' ? 72 : isPhone ? 48 : 56,
            borderRadius: 0.6,
            bgcolor: 'var(--gt-name-plate)',
            fontSize: size === 'large' ? '0.72rem' : isPhone ? '0.55rem' : '0.6rem',
            fontWeight: 700,
            textAlign: 'center',
            boxShadow: '0 2px 0 rgb(0 0 0 / 35%)',
            color: 'var(--gt-text)',
            lineHeight: 1.15,
          }}
        >
          {label}
        </Typography>
        {statusLabel ? (
          <Typography
            component="div"
            noWrap
            sx={{
              position: 'absolute',
              left: '50%',
              bottom: -22,
              zIndex: 2,
              transform: 'translateX(-50%)',
              px: 0.75,
              py: 0.15,
              borderRadius: 0.5,
              bgcolor:
                statusLabel === 'Turn'
                  ? 'color-mix(in srgb, var(--gt-accent) 88%, #1a1210)'
                  : 'rgb(246 239 228 / 88%)',
              color: statusLabel === 'Turn' ? '#1a1210' : '#5a4030',
              fontSize: '0.6rem',
              fontWeight: 700,
              whiteSpace: 'nowrap',
              boxShadow:
                statusLabel === 'Turn'
                  ? '0 0 8px color-mix(in srgb, var(--gt-accent) 55%, transparent)'
                  : 'none',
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
