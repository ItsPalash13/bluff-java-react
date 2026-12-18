import { useEffect, useState, type ReactNode } from 'react'
import { Link as RouterLink } from 'react-router-dom'
import Alert from '@mui/material/Alert'
import Avatar from '@mui/material/Avatar'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import FormControl from '@mui/material/FormControl'
import IconButton from '@mui/material/IconButton'
import InputLabel from '@mui/material/InputLabel'
import Link from '@mui/material/Link'
import MenuItem from '@mui/material/MenuItem'
import Paper from '@mui/material/Paper'
import Select from '@mui/material/Select'
import Stack from '@mui/material/Stack'
import Tooltip from '@mui/material/Tooltip'
import Typography from '@mui/material/Typography'
import CloseIcon from '@mui/icons-material/Close'
import ContentCopyIcon from '@mui/icons-material/ContentCopy'
import EditIcon from '@mui/icons-material/Edit'
import ButtonLoader from '../../../components/ButtonLoader'
import GuestIdentityForm from '../../../components/GuestIdentityForm'
import SpeechBubble from '../../../components/SpeechBubble'
import ToastStack, { type Toast } from '../../../components/ToastStack'
import { getAvatarImageId } from '../../../guest/avatarPreference'
import { getDisplayName } from '../../../guest/displayName'
import { usePresenceOnline } from '../../../hooks/usePresenceOnline'
import {
  avatarUrl,
  themeLinkColor,
  themeMenuPaperSx,
  themePanelSx,
  themeSectionSx,
  themeSelectSx,
  themeSurfaceSx,
  useGameTheme,
} from '../../../themes'
import { actorKey } from '../../../lib/actorKey'
import type { Actor, Game, Room, RoomMember } from '../../../types'
import { memberLabel } from '../../../ws/roomSocket'
import GamePodiumPopup from '../game/GamePodiumPopup'
import {
  CARDS_PER_PLAYER_STEP,
  MIN_CARDS_PER_PLAYER,
  MIN_PLAYERS,
  handSizeOptions,
  maxCardsPerPlayer,
  seatTag,
  seatedMembers,
} from '../roomRules'
import { getComposePortalHost } from '../composePortalHost'
// import RoomChatCompose from './RoomChatCompose'
import RoomInfoPanel from './RoomInfoPanel'

const screenLayoutSx = {
  display: 'grid',
  placeItems: 'center',
  p: 3,
}

/** Applies disconnect grace so red ring is not instant. */
function PresenceOnline({
  online,
  children,
}: {
  online: boolean
  children: (displayOnline: boolean) => ReactNode
}) {
  return children(usePresenceOnline(online))
}

type RoomLobbyProps = {
  room: Room
  me: Actor | null
  error: string
  pending: boolean
  toasts: Toast[]
  speechByActor: Record<string, string>
  socketFatal: string | null
  podiumGame: Game | null
  podiumOpen: boolean
  onDismissPodium: () => void
  onLock: () => void
  onUnlock: () => void
  onLeave: () => void
  onRemoveMember: (member: RoomMember) => void
  onUpdateProfile: (displayName: string, avatarImageId: string) => Promise<boolean>
  onStartGame: (cardsPerPlayer: number) => void
  onSpeechSent?: (text: string) => void
}

export default function RoomLobby({
  room,
  me,
  error,
  pending,
  toasts,
  speechByActor,
  socketFatal,
  podiumGame,
  podiumOpen,
  onDismissPodium,
  onLock,
  onUnlock,
  onLeave,
  onRemoveMember,
  onUpdateProfile,
  onStartGame,
  onSpeechSent: _onSpeechSent,
}: RoomLobbyProps) {
  void _onSpeechSent
  const { theme } = useGameTheme()
  const screenSx = { ...themeSurfaceSx(theme, 'room'), ...screenLayoutSx }
  const widePaperSx = themePanelSx(theme, { wide: true })
  const sectionSx = themeSectionSx(theme)
  const isAdmin = Boolean(room.admin)
  const members = Array.isArray(room.members) ? room.members : []
  const players = seatedMembers(members)
  const playerCount = players.length
  const cardsMax = playerCount >= MIN_PLAYERS ? maxCardsPerPlayer(playerCount) : MIN_CARDS_PER_PLAYER
  const handSizes = handSizeOptions(playerCount)
  const allPlayersOnline = players.length > 0 && players.every((member) => member.online)
  const canStart =
    isAdmin && playerCount >= MIN_PLAYERS && playerCount <= 4 && allPlayersOnline
  const myKey = me ? actorKey(me.type, me.id) : null
  const myMembership = myKey
    ? members.find((member) => actorKey(member.actorType, member.actorId) === myKey)
    : null
  const [cardsPerPlayer, setCardsPerPlayer] = useState(MIN_CARDS_PER_PLAYER)
  const [linkCopied, setLinkCopied] = useState(false)
  // const [composeOpen, setComposeOpen] = useState(false)
  const [editingLook, setEditingLook] = useState(false)
  const [nameDraft, setNameDraft] = useState(
    () => myMembership?.displayName || getDisplayName() || '',
  )
  const [avatarDraft, setAvatarDraft] = useState(
    () => myMembership?.avatarImageId || getAvatarImageId(),
  )
  const composePortalHost = getComposePortalHost()
  const showingPodium = Boolean(podiumGame && podiumOpen)
  const menuPaperSx = themeMenuPaperSx(theme)

  const membershipName = myMembership?.displayName || ''
  const membershipAvatar = myMembership?.avatarImageId || ''

  useEffect(() => {
    if (!myMembership || editingLook) {
      return
    }
    setNameDraft(membershipName || getDisplayName() || '')
    setAvatarDraft(membershipAvatar || getAvatarImageId())
  }, [myMembership, membershipName, membershipAvatar, editingLook])

  const tableStatus = [
    room.locked ? 'Private table' : 'Open table',
    isAdmin ? 'you host' : null,
  ]
    .filter(Boolean)
    .join(' · ')
  const dealHint = `${MIN_PLAYERS}–4 players, all ready. Hand sizes: ${MIN_CARDS_PER_PLAYER}, multiples of ${CARDS_PER_PLAYER_STEP}, and max ${cardsMax}.`
  const waitHint =
    playerCount < MIN_PLAYERS
      ? `Waiting for players (${playerCount}/${MIN_PLAYERS})`
      : !allPlayersOnline
        ? 'Everyone needs to be ready'
        : canStart
          ? 'Ready to deal'
          : 'Almost ready…'

  useEffect(() => {
    const options = handSizeOptions(playerCount)
    setCardsPerPlayer((prev) => (options.includes(prev) ? prev : (options[0] ?? MIN_CARDS_PER_PLAYER)))
  }, [playerCount])

  return (
    <Box component="main" sx={{ ...screenSx, alignContent: 'center', justifyItems: 'center', position: 'relative' }}>
      <GamePodiumPopup game={podiumGame} open={showingPodium} onBack={onDismissPodium} />
      <Link
        component={RouterLink}
        to="/"
        sx={{
          position: 'absolute',
          top: 16,
          left: 16,
          zIndex: 5,
          fontWeight: 800,
          color: themeLinkColor(theme),
          textShadow: '0 1px 2px rgb(0 0 0 / 55%)',
        }}
      >
        Lobby
      </Link>

      <Paper sx={{ ...widePaperSx, width: 'min(100%, 560px)', position: 'relative' }} component="section">
        <RoomInfoPanel
          tableStatus={tableStatus}
          dealHint={dealHint}
          waitHint={waitHint}
          showWaitHint={!canStart || !isAdmin}
        />

        <Box sx={{ pr: 4 }}>
          <Typography variant="overline">Table</Typography>
          <Stack direction="row" spacing={0.5} useFlexGap sx={{ alignItems: 'center' }}>
            <Typography variant="h1" sx={{ m: 0 }}>
              {room.code}
            </Typography>
            <Tooltip
              title={linkCopied ? 'Link copied' : 'Copy invite link'}
              slotProps={{
                popper: { container: composePortalHost ?? undefined },
              }}
            >
              <IconButton
                size="small"
                aria-label="Copy invite link"
                onClick={async () => {
                  const url = `${window.location.origin}/${room.code}`
                  try {
                    await navigator.clipboard.writeText(url)
                    setLinkCopied(true)
                    window.setTimeout(() => setLinkCopied(false), 1600)
                  } catch {
                    window.prompt('Copy invite link', url)
                  }
                }}
                  sx={{
                    color: themeLinkColor(theme),
                    mt: 0.25,
                  }}
                >
                  <ContentCopyIcon fontSize="small" />
                </IconButton>
            </Tooltip>
          </Stack>
        </Box>

        {socketFatal ? (
          <Alert severity="error">Connection lost. Head back to the lobby and rejoin.</Alert>
        ) : null}
        {error ? <Alert severity="error">{error}</Alert> : null}

        <Box sx={sectionSx}>
          <Typography variant="h6" component="h2" sx={{ m: 0, fontSize: '1.05rem' }}>
            At the table
          </Typography>
          <Box
            component="ul"
            sx={{
              listStyle: 'none',
              m: 0,
              p: 0,
              display: 'flex',
              flexWrap: 'wrap',
              justifyContent: 'center',
              gap: 2,
            }}
          >
            {members.map((member) => {
              const key = actorKey(member.actorType, member.actorId)
              const isSelf = myKey != null && key === myKey
              const tag = seatTag(member)
              const previewName = isSelf
                ? nameDraft.trim() || memberLabel(member)
                : memberLabel(member)
              const label = previewName
              const speech = speechByActor[key]
              const portrait = avatarUrl(isSelf ? avatarDraft || member.avatarImageId : member.avatarImageId)
              const canKick = isAdmin && !isSelf
              return (
                <PresenceOnline key={key} online={Boolean(member.online)}>
                  {(ready) => (
                <Box
                  component="li"
                  sx={{
                    position: 'relative',
                    width: 92,
                    display: 'flex',
                    flexDirection: 'column',
                    alignItems: 'center',
                    gap: 0.75,
                  }}
                >
                  {speech ? (
                    <Box
                      sx={{
                        position: 'absolute',
                        left: '50%',
                        bottom: '100%',
                        zIndex: 2,
                        transform: 'translateX(-50%)',
                        mb: 0.5,
                      }}
                    >
                      <SpeechBubble text={speech} maxWidth="min(220px, 70vw)" />
                    </Box>
                  ) : null}
                  <Box
                    sx={{
                      position: 'relative',
                      width: 72,
                      height: 72,
                      borderRadius: '50%',
                      '&:hover .table-seat__kick': {
                        opacity: 1,
                        pointerEvents: 'auto',
                      },
                    }}
                  >
                    <Avatar
                      src={portrait || undefined}
                      alt=""
                      title={`${label}${ready ? ' · ready' : ' · away'}${isSelf ? ' · you' : ''} · ${tag}`}
                      onClick={isSelf ? () => setEditingLook(true) : undefined}
                      sx={{
                        width: 72,
                        height: 72,
                        bgcolor: '#2f6b3a',
                        border: `3px solid ${ready ? '#3ecf6a' : '#e04545'}`,
                        boxShadow: ready
                          ? '0 0 0 2px rgb(62 207 106 / 25%)'
                          : '0 0 0 2px rgb(224 69 69 / 20%)',
                        cursor: isSelf ? 'pointer' : 'default',
                        '& img': { imageRendering: 'pixelated', objectFit: 'cover' },
                      }}
                    >
                      {(label || '?').slice(0, 1).toUpperCase()}
                    </Avatar>
                    {isSelf ? (
                      <IconButton
                        type="button"
                        size="small"
                        aria-label="Edit name and avatar"
                        disabled={pending}
                        onClick={() => setEditingLook(true)}
                        sx={{
                          position: 'absolute',
                          top: -6,
                          right: -6,
                          width: 26,
                          height: 26,
                          bgcolor: theme.accent,
                          color: '#1a1208',
                          border: `2px solid ${theme.panelBorder ?? theme.accent}`,
                          borderRadius: theme.chrome.kickRadius,
                          boxShadow: '0 2px 6px rgb(0 0 0 / 45%)',
                          '&:hover': {
                            bgcolor: theme.accent,
                            filter: 'brightness(1.08)',
                          },
                        }}
                      >
                        <EditIcon sx={{ fontSize: 14 }} />
                      </IconButton>
                    ) : null}
                    {canKick ? (
                      <IconButton
                        className="table-seat__kick"
                        type="button"
                        size="small"
                        aria-label={`Remove ${label}`}
                        disabled={pending}
                        onClick={() => onRemoveMember(member)}
                        sx={{
                          position: 'absolute',
                          top: -6,
                          right: -6,
                          width: 26,
                          height: 26,
                          opacity: 0,
                          pointerEvents: 'none',
                          bgcolor: '#c62828',
                          color: '#fff',
                          border: `2px solid ${theme.accent}`,
                          borderRadius: theme.chrome.kickRadius,
                          boxShadow: '0 2px 6px rgb(0 0 0 / 45%)',
                          transition: 'opacity 0.12s ease',
                          '&:hover': {
                            bgcolor: '#b71c1c',
                          },
                          '&.Mui-disabled': {
                            opacity: 0.35,
                            bgcolor: '#c62828',
                            color: '#fff',
                          },
                        }}
                      >
                        <CloseIcon sx={{ fontSize: 16 }} />
                      </IconButton>
                    ) : null}
                  </Box>
                  <Typography
                    component={isSelf ? 'button' : 'span'}
                    type={isSelf ? 'button' : undefined}
                    noWrap
                    title={label}
                    onClick={isSelf ? () => setEditingLook(true) : undefined}
                    sx={{
                      maxWidth: 92,
                      fontWeight: 700,
                      fontSize: '0.8rem',
                      textAlign: 'center',
                      lineHeight: 1.2,
                      ...(isSelf
                        ? {
                            appearance: 'none',
                            border: 0,
                            background: 'none',
                            color: 'inherit',
                            cursor: 'pointer',
                            p: 0,
                            textDecoration: editingLook ? 'underline' : 'none',
                            textUnderlineOffset: 3,
                            '&:hover': { textDecoration: 'underline' },
                          }
                        : null),
                    }}
                  >
                    {label}
                    {isSelf ? ' · you' : ''}
                  </Typography>
                  <Typography
                    component="span"
                    sx={{
                      fontSize: '0.68rem',
                      color: 'text.secondary',
                      textTransform: 'uppercase',
                      letterSpacing: '0.04em',
                      lineHeight: 1,
                    }}
                  >
                    {tag}
                  </Typography>
                </Box>
                  )}
                </PresenceOnline>
              )
            })}
          </Box>
          {myMembership && editingLook ? (
            <Stack spacing={1.25} useFlexGap sx={{ mt: 1.5 }}>
              <Typography variant="subtitle2" sx={{ m: 0, fontWeight: 700 }}>
                Your look
              </Typography>
              <GuestIdentityForm
                name={nameDraft}
                onNameChange={setNameDraft}
                avatarImageId={avatarDraft}
                onAvatarChange={setAvatarDraft}
                nameAutoFocus
              />
              <Stack direction="row" spacing={1} useFlexGap sx={{ flexWrap: 'wrap' }}>
                <Button
                  type="button"
                  variant="contained"
                  disabled={pending}
                  aria-busy={pending}
                  onClick={async () => {
                    if (await onUpdateProfile(nameDraft, avatarDraft)) {
                      setEditingLook(false)
                    }
                  }}
                >
                  {pending ? <ButtonLoader /> : 'Save'}
                </Button>
                <Button
                  type="button"
                  variant="contained"
                  color="secondary"
                  disabled={pending}
                  onClick={() => {
                    setNameDraft(myMembership.displayName || getDisplayName() || '')
                    setAvatarDraft(myMembership.avatarImageId || getAvatarImageId())
                    setEditingLook(false)
                  }}
                >
                  Cancel
                </Button>
              </Stack>
            </Stack>
          ) : null}
        </Box>

        <Box sx={sectionSx}>
          <Typography variant="h6" component="h2" sx={{ m: 0, fontSize: '1.05rem' }}>
            Deal
          </Typography>
          <Stack spacing={1.25} useFlexGap>
            <FormControl
              fullWidth
              size="small"
              disabled={!isAdmin || pending || playerCount < MIN_PLAYERS || handSizes.length === 0}
            >
              <InputLabel id="cards-per-player-label">Hand size</InputLabel>
              <Select
                labelId="cards-per-player-label"
                label="Hand size"
                value={handSizes.includes(cardsPerPlayer) ? cardsPerPlayer : (handSizes[0] ?? '')}
                onChange={(event) => setCardsPerPlayer(Number(event.target.value))}
                sx={themeSelectSx(theme)}
                MenuProps={{
                  container: composePortalHost ?? undefined,
                  ...(menuPaperSx
                    ? {
                        PaperProps: {
                          sx: menuPaperSx,
                        },
                      }
                    : null),
                }}
              >
                {handSizes.map((value) => (
                  <MenuItem key={value} value={value}>
                    {value} cards
                  </MenuItem>
                ))}
              </Select>
            </FormControl>
            {isAdmin ? (
              <Tooltip
                title={!canStart ? waitHint : ''}
                slotProps={{
                  popper: { container: composePortalHost ?? undefined },
                }}
              >
                <span>
                  <Button
                    type="button"
                    variant="contained"
                    disabled={pending || !canStart || handSizes.length === 0}
                    aria-busy={pending}
                    onClick={() => onStartGame(cardsPerPlayer)}
                    fullWidth
                  >
                    {pending ? <ButtonLoader /> : podiumGame ? 'Start new game' : 'Start game'}
                  </Button>
                </span>
              </Tooltip>
            ) : (
              <Typography variant="body2" color="text.secondary">
                Host picks hand size and deals
              </Typography>
            )}
          </Stack>
        </Box>

        <Stack direction="row" spacing={1.25} useFlexGap sx={{ flexWrap: 'wrap' }}>
          {isAdmin ? (
            room.locked ? (
              <Button type="button" variant="contained" disabled={pending} onClick={onUnlock}>
                Open table
              </Button>
            ) : (
              <Button type="button" variant="contained" disabled={pending} onClick={onLock}>
                Close table
              </Button>
            )
          ) : null}
          <Button type="button" variant="contained" color="secondary" disabled={pending} onClick={onLeave}>
            Leave
          </Button>
        </Stack>
      </Paper>

      {/* Chat compose disabled for now.
      <RoomChatCompose
        variant="lobby"
        onSpeechSent={onSpeechSent}
        onComposeOpenChange={setComposeOpen}
      />
      */}
      <ToastStack toasts={toasts} composeOpen={false} />
    </Box>
  )
}
