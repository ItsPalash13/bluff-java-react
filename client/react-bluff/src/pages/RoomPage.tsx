import { useCallback, useEffect, useRef, useState, type FormEvent } from 'react'
import { Link as RouterLink, useLocation, useNavigate, useParams } from 'react-router-dom'
import {
  Alert,
  Box,
  Button,
  Chip,
  FormControl,
  InputLabel,
  Link,
  MenuItem,
  Paper,
  Select,
  Stack,
  TextField,
  Typography,
} from '@mui/material'
import * as actorApi from '../api/actor'
import * as gameApi from '../api/game'
import { ApiError } from '../api/http'
import { joinRoomErrorMessage } from '../api/roomErrors'
import * as roomsApi from '../api/rooms'
import { useAuth } from '../auth/useAuth'
import { allowsAnonymous } from '../config'
import { getDisplayName, setDisplayName } from '../guest/displayName'
import type {
  Actor,
  FeedItem,
  Game,
  GamePayload,
  PlayingCard,
  Room,
  RoomEvent,
  RoomMember,
} from '../types'
import RoomRealtimeProvider from '../ws/RoomRealtimeProvider'
import { useRoomRealtime } from '../ws/roomRealtimeContext'
import { memberLabel } from '../ws/roomSocket'

const MIN_PLAYERS = 2
const MIN_CARDS_PER_PLAYER = 5
const DECK_SIZE = 52

const screenSx = {
  minHeight: '100vh',
  display: 'grid',
  placeItems: 'center',
  p: 3,
}

const paperSx = {
  width: 'min(100%, 400px)',
  p: 3.5,
  display: 'grid',
  gap: 1.75,
  borderRadius: 2,
  boxShadow: '0 18px 40px rgb(0 0 0 / 25%)',
}

const widePaperSx = {
  ...paperSx,
  width: 'min(100%, 560px)',
}

const sectionSx = {
  display: 'grid',
  gap: 1.5,
  pt: 1,
  borderTop: 1,
  borderColor: 'divider',
}

const memberRowSx = {
  display: 'flex',
  alignItems: 'center',
  justifyContent: 'space-between',
  gap: 1.5,
  p: 1.25,
  bgcolor: '#fffdf8',
  border: 1,
  borderColor: 'divider',
  borderRadius: 1,
}

type Toast = { id: number; text: string }

type LocationState = {
  room?: Room
}

function actorKey(type: string, id: string) {
  return `${type}:${id}`
}

function seatedMembers(members: RoomMember[]) {
  return members.filter((member) => member.role !== 'SPECTATOR')
}

function maxCardsPerPlayer(playerCount: number) {
  return Math.floor(DECK_SIZE / playerCount)
}

function errorMessage(err: unknown, fallback: string) {
  return err instanceof Error ? err.message || fallback : fallback
}

export default function RoomPage() {
  const { roomCode: roomCodeParam } = useParams()
  const roomCode = (roomCodeParam || '').toLowerCase()
  const location = useLocation()
  const navigate = useNavigate()
  const { user, ready } = useAuth()
  const locationRoom = (location.state as LocationState | null)?.room
  const [room, setRoom] = useState<Room | null>(locationRoom ?? null)
  const [me, setMe] = useState<Actor | null>(null)
  const [nameDraft, setNameDraft] = useState(() => getDisplayName() || '')
  const [error, setError] = useState('')
  const [pending, setPending] = useState(false)
  const [loading, setLoading] = useState(!locationRoom)
  const [toasts, setToasts] = useState<Toast[]>([])
  const [feedItems, setFeedItems] = useState<FeedItem[]>([])
  const [game, setGame] = useState<Game | null>(null)
  const [hand, setHand] = useState<PlayingCard[]>([])
  const revisionRef = useRef(room?.revision ?? 0)
  const toastIdRef = useRef(0)
  const meRef = useRef<Actor | null>(null)

  const applyGame = useCallback((payload: GamePayload | null | undefined) => {
    if (!payload?.game) {
      setGame(null)
      setHand([])
      return
    }
    setGame(payload.game)
    setHand(Array.isArray(payload.hand) ? payload.hand : [])
  }, [])

  const refreshGame = useCallback(async () => {
    try {
      applyGame(await gameApi.getGame(roomCode))
    } catch (err) {
      if (err instanceof ApiError && err.status === 404) {
        applyGame(null)
        return
      }
      throw err
    }
  }, [applyGame, roomCode])

  const isGuest = allowsAnonymous && !user

  useEffect(() => {
    meRef.current = me
  }, [me])

  useEffect(() => {
    setFeedItems([])
    setGame(null)
    setHand([])
  }, [roomCode])

  function pushToast(text: string) {
    const id = ++toastIdRef.current
    setToasts((prev) => [...prev.slice(-4), { id, text }])
    setTimeout(() => {
      setToasts((prev) => prev.filter((item) => item.id !== id))
    }, 4000)
  }

  const appendFeedItem = useCallback((message: FeedItem) => {
    if (!message?.id) {
      return
    }
    setFeedItems((prev) => {
      if (prev.some((item) => item.id === message.id)) {
        return prev
      }
      const next = [...prev, message]
      return next.length > 50 ? next.slice(-50) : next
    })
  }, [])

  const applyRoom = useCallback((next: Room | null | undefined, { keepAdmin = true } = {}) => {
    if (!next) {
      return
    }
    const revision = next.revision ?? 0
    if (revision < revisionRef.current) {
      return
    }
    revisionRef.current = revision
    setRoom((prev) => ({
      ...next,
      admin: keepAdmin ? Boolean(prev?.admin ?? next.admin) : Boolean(next.admin),
    }))
  }, [])

  const handleSocketEvent = useCallback(
    (event: RoomEvent) => {
      if (!event || (event.roomCode && event.roomCode.toLowerCase() !== roomCode)) {
        return
      }
      if (typeof event.revision === 'number' && event.revision < revisionRef.current) {
        return
      }
      if (event.revision != null) {
        revisionRef.current = Math.max(revisionRef.current, event.revision)
      }

      const mergeEventRoom = (eventRoom: Room | undefined) => {
        if (eventRoom) {
          applyRoom(eventRoom, { keepAdmin: true })
        }
      }

      switch (event.type) {
        case 'FEED_ITEM_ADDED':
          appendFeedItem({
            id: event.messageId!,
            roomCode: event.roomCode,
            kind: event.kind || 'user',
            actorType: event.actorType,
            actorId: event.actorId,
            displayName: event.displayName,
            text: event.text,
            createdAt: event.createdAt,
          })
          break
        case 'FEED_SYSTEM_ITEM':
          appendFeedItem({
            id: event.messageId!,
            roomCode: event.roomCode,
            kind: 'system',
            displayName: event.displayName || 'System',
            text: event.text,
            createdAt: event.createdAt,
          })
          break
        case 'ROOM_SNAPSHOT':
        case 'ROOM_UPDATED':
          mergeEventRoom(event.room)
          break
        case 'MEMBER_JOINED':
        case 'MEMBER_DISCONNECTED':
        case 'MEMBER_RECONNECTED':
        case 'ADMIN_CHANGED':
          mergeEventRoom(event.room)
          break
        case 'MEMBER_LEFT': {
          const self = meRef.current
          const removedSelf =
            self &&
            event.member &&
            event.member.actorType === self.type &&
            event.member.actorId === self.id
          if (removedSelf) {
            pushToast(
              event.reason === 'REMOVED' ? 'You were removed from the room' : 'You left the room',
            )
            setRoom(null)
            setGame(null)
            setHand([])
            navigate('/', { replace: true })
            break
          }
          mergeEventRoom(event.room)
          break
        }
        case 'ROOM_CLOSED':
          pushToast('Room closed')
          setRoom(null)
          setGame(null)
          setHand([])
          navigate('/', { replace: true })
          break
        case 'GAME_STARTED':
        case 'GAME_CARDS_PLAYED':
        case 'GAME_PASSED':
        case 'GAME_FLUSHED':
        case 'GAME_CHALLENGED':
          void refreshGame().catch(() => {
            if (event.game) {
              setGame(event.game)
            }
          })
          break
        case 'GAME_TURN_TIMEOUT':
          if (event.game) {
            setGame(event.game)
          } else {
            void refreshGame().catch(() => {})
          }
          break
        case 'GAME_PLAYER_DISCONNECTED':
        case 'GAME_PLAYER_RECONNECTED':
        case 'GAME_PLAYER_REMOVED':
        case 'GAME_ENDED':
        case 'GAME_ABORTED':
          if (event.game) {
            setGame(event.game)
          } else {
            void refreshGame().catch(() => {})
          }
          if (event.type === 'GAME_PLAYER_REMOVED') {
            void refreshGame().catch(() => {})
          }
          break
        default:
          mergeEventRoom(event.room)
      }
    },
    [appendFeedItem, applyRoom, navigate, refreshGame, roomCode],
  )

  useEffect(() => {
    if (!ready) {
      return
    }
    let active = true
    actorApi
      .getMe()
      .then((actor) => {
        if (active) {
          setMe(actor)
        }
      })
      .catch(() => {
        if (active) {
          setMe(null)
        }
      })
    return () => {
      active = false
    }
  }, [ready, user])

  useEffect(() => {
    if (!ready || locationRoom) {
      setLoading(false)
      return
    }
    let active = true
    setLoading(true)
    roomsApi
      .getRoom(roomCode)
      .then((found) => {
        if (!active) return
        applyRoom(found)
        setError('')
      })
      .catch(() => {
        // Not a member yet — show join gate.
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [applyRoom, roomCode, locationRoom, ready])

  useEffect(() => {
    if (!ready || !room) {
      return
    }
    let active = true
    refreshGame().catch(() => {
      if (active) {
        applyGame(null)
      }
    })
    return () => {
      active = false
    }
  }, [ready, room?.code, refreshGame, applyGame])

  async function run(action: () => Promise<Room | void>) {
    setError('')
    setPending(true)
    try {
      const result = await action()
      if (result) {
        applyRoom(result)
      }
    } catch (err) {
      setError(errorMessage(err, 'Action failed'))
    } finally {
      setPending(false)
    }
  }

  async function onJoin(event: FormEvent, asSpectator = false) {
    event.preventDefault()
    setError('')
    setPending(true)
    try {
      let displayName = getDisplayName()
      if (isGuest) {
        displayName = setDisplayName(nameDraft)
        if (!displayName) {
          setError('Name is required')
          setPending(false)
          return
        }
        const actor = await actorApi.getMe()
        setMe(actor)
      } else {
        displayName = user?.name || displayName
      }
      const joined = asSpectator
        ? await roomsApi.spectateRoom(roomCode, displayName)
        : await roomsApi.joinRoom(roomCode, displayName)
      applyRoom(joined)
    } catch (err) {
      setError(joinRoomErrorMessage(err, { asSpectator }))
    } finally {
      setPending(false)
    }
  }

  async function onLeave() {
    setError('')
    setPending(true)
    try {
      await roomsApi.leaveRoom(roomCode)
      navigate('/', { replace: true })
    } catch (err) {
      setError(errorMessage(err, 'Could not leave room'))
      setPending(false)
    }
  }

  async function onRemoveMember(member: RoomMember) {
    await run(async () => {
      await roomsApi.removePlayer(roomCode, {
        actorType: member.actorType,
        actorId: member.actorId,
      })
      return roomsApi.getRoom(roomCode)
    })
  }

  async function onDelete() {
    setError('')
    setPending(true)
    try {
      await roomsApi.deleteRoom(roomCode)
      navigate('/', { replace: true })
    } catch (err) {
      setError(errorMessage(err, 'Could not delete room'))
      setPending(false)
    }
  }

  async function onStartGame(cardsPerPlayer: number) {
    setError('')
    setPending(true)
    try {
      applyGame(await gameApi.startGame(roomCode, cardsPerPlayer))
      applyRoom(await roomsApi.getRoom(roomCode))
    } catch (err) {
      setError(errorMessage(err, 'Could not start game'))
    } finally {
      setPending(false)
    }
  }

  async function onPlayCards(cards: PlayingCard[], declaredRank?: string) {
    setError('')
    setPending(true)
    try {
      applyGame(await gameApi.playCards(roomCode, cards, declaredRank))
    } catch (err) {
      setError(errorMessage(err, 'Could not play cards'))
    } finally {
      setPending(false)
    }
  }

  async function onPassTurn() {
    setError('')
    setPending(true)
    try {
      applyGame(await gameApi.passTurn(roomCode))
    } catch (err) {
      setError(errorMessage(err, 'Could not pass'))
    } finally {
      setPending(false)
    }
  }

  async function onChallenge() {
    setError('')
    setPending(true)
    try {
      applyGame(await gameApi.challenge(roomCode))
    } catch (err) {
      setError(errorMessage(err, 'Could not challenge'))
    } finally {
      setPending(false)
    }
  }

  const leaveToJoinAfterReconnectFailure = useCallback(() => {
    roomsApi.leaveRoom(roomCode).catch(() => {})
    setRoom(null)
    setGame(null)
    setHand([])
    setFeedItems([])
    setError('Connection unstable — rejoin the room when ready.')
    navigate(`/${roomCode}`, { replace: true })
  }, [navigate, roomCode])

  if (!ready || loading) {
    return (
      <Box component="main" sx={screenSx}>
        <Typography color="common.white">Loading room…</Typography>
      </Box>
    )
  }

  if (!room) {
    const joinDisabled = pending || (isGuest && !nameDraft.trim()) || (!isGuest && !user)
    return (
      <Box component="main" sx={screenSx}>
        <Paper component="form" onSubmit={(event) => onJoin(event, false)} sx={paperSx}>
          <Typography variant="overline">Room</Typography>
          <Typography variant="h1">{roomCode}</Typography>

          {isGuest ? (
            <TextField
              label="Name"
              type="text"
              name="displayName"
              autoComplete="nickname"
              value={nameDraft}
              onChange={(event) => setNameDraft(event.target.value)}
              required
              autoFocus
            />
          ) : (
            <Typography>Playing as {user?.name}</Typography>
          )}

          {error ? <Alert severity="error">{error}</Alert> : null}

          <Stack direction="row" spacing={1.25} useFlexGap sx={{ flexWrap: 'wrap' }}>
            <Button type="submit" variant="contained" disabled={joinDisabled}>
              {pending ? 'Joining…' : 'Join as player'}
            </Button>
            <Button
              type="button"
              variant="contained"
              color="secondary"
              disabled={joinDisabled}
              onClick={(event) => onJoin(event, true)}
            >
              Join as spectator
            </Button>
          </Stack>

          <Typography variant="body2">
            <Link component={RouterLink} to="/">
              Back to lobby
            </Link>
          </Typography>
        </Paper>
      </Box>
    )
  }

  return (
    <RoomRealtimeProvider
      roomCode={room.code}
      onEvent={handleSocketEvent}
      onRoomSync={applyRoom}
      onReconnectFailed={leaveToJoinAfterReconnectFailure}
    >
      <RoomSession
        room={room}
        me={me}
        game={game}
        hand={hand}
        error={error}
        pending={pending}
        toasts={toasts}
        feedItems={feedItems}
        onLock={() => run(() => roomsApi.lockRoom(roomCode))}
        onUnlock={() => run(() => roomsApi.unlockRoom(roomCode))}
        onLeave={onLeave}
        onRemoveMember={onRemoveMember}
        onDelete={onDelete}
        onStartGame={onStartGame}
        onPlayCards={onPlayCards}
        onPassTurn={onPassTurn}
        onChallenge={onChallenge}
      />
    </RoomRealtimeProvider>
  )
}

type RoomSessionProps = {
  room: Room
  me: Actor | null
  game: Game | null
  hand: PlayingCard[]
  error: string
  pending: boolean
  toasts: Toast[]
  feedItems: FeedItem[]
  onLock: () => void
  onUnlock: () => void
  onLeave: () => void
  onRemoveMember: (member: RoomMember) => void
  onDelete: () => void
  onStartGame: (cardsPerPlayer: number) => void
  onPlayCards: (cards: PlayingCard[], declaredRank?: string) => void
  onPassTurn: () => void
  onChallenge: () => void
}

function RoomSession({
  room,
  me,
  game,
  hand,
  error,
  pending,
  toasts,
  feedItems,
  onLock,
  onUnlock,
  onLeave,
  onRemoveMember,
  onDelete,
  onStartGame,
  onPlayCards,
  onPassTurn,
  onChallenge,
}: RoomSessionProps) {
  const { status: socketStatus, fatal: socketFatal, sendFeedItem } = useRoomRealtime()
  const isAdmin = Boolean(room.admin)
  const members = Array.isArray(room.members) ? room.members : []
  const players = seatedMembers(members)
  const playerCount = players.length
  const cardsMax = playerCount >= MIN_PLAYERS ? maxCardsPerPlayer(playerCount) : MIN_CARDS_PER_PLAYER
  const allPlayersOnline = players.length > 0 && players.every((member) => member.online)
  const gameOver = game?.status === 'FINISHED' || game?.status === 'ABORTED'
  const canStart =
    isAdmin &&
    (!game || gameOver) &&
    playerCount >= MIN_PLAYERS &&
    playerCount <= 4 &&
    allPlayersOnline
  const myKey = me ? actorKey(me.type, me.id) : null
  const myMembership = myKey
    ? members.find((member) => actorKey(member.actorType, member.actorId) === myKey)
    : null
  const isSpectator = myMembership?.role === 'SPECTATOR'
  const [draft, setDraft] = useState('')
  const [feedError, setFeedError] = useState('')
  const [sending, setSending] = useState(false)
  const [cardsPerPlayer, setCardsPerPlayer] = useState(MIN_CARDS_PER_PLAYER)
  const feedLogRef = useRef<HTMLUListElement | null>(null)

  useEffect(() => {
    setCardsPerPlayer((prev) => Math.min(Math.max(prev, MIN_CARDS_PER_PLAYER), cardsMax))
  }, [cardsMax])

  useEffect(() => {
    const el = feedLogRef.current
    if (el) {
      el.scrollTop = el.scrollHeight
    }
  }, [feedItems])

  function submitFeedItem(event: FormEvent) {
    event.preventDefault()
    const text = draft.trim()
    if (!text || sending) {
      return
    }
    setFeedError('')
    setSending(true)
    try {
      sendFeedItem(text)
      setDraft('')
    } catch (err) {
      setFeedError(errorMessage(err, 'Could not send'))
    } finally {
      setSending(false)
    }
  }

  return (
    <Box component="main" sx={{ ...screenSx, alignContent: 'center' }}>
      <Box
        sx={{
          display: 'grid',
          gridTemplateColumns: {
            xs: '1fr',
            md: 'minmax(0, 560px) minmax(260px, 320px)',
          },
          gap: 2,
          width: 'min(100%, 920px)',
          alignItems: 'stretch',
        }}
      >
        <Paper sx={widePaperSx} component="section">
          <Stack direction="row" spacing={2} useFlexGap sx={{ justifyContent: 'space-between', alignItems: 'flex-start' }}>
            <Box>
              <Typography variant="overline">Room</Typography>
              <Typography variant="h1">{room.code}</Typography>
              <Typography>
                {room.locked ? 'locked' : 'open'}
                {isAdmin ? ' · you are admin' : ''}
                {isSpectator ? ' · spectating' : ''}
                {' · '}
                {socketStatus}
              </Typography>
            </Box>
            <Link component={RouterLink} to="/">
              Lobby
            </Link>
          </Stack>

          {socketFatal ? (
            <Alert severity="error">
              {socketFatal}. Go to Lobby and join again if you were timed out.
            </Alert>
          ) : null}
          {error ? <Alert severity="error">{error}</Alert> : null}

          <Box sx={sectionSx}>
            <Typography variant="h6" component="h2" sx={{ m: 0, fontSize: '1.05rem' }}>
              Players
            </Typography>
            <Stack spacing={1} useFlexGap component="ul" sx={{ listStyle: 'none', m: 0, p: 0 }}>
              {members.map((member) => {
                const key = actorKey(member.actorType, member.actorId)
                const isSelf = myKey != null && key === myKey
                return (
                  <Box key={key} component="li" sx={memberRowSx}>
                    <Typography component="span">
                      {memberLabel(member)}
                      {isSelf ? (
                        <Typography component="span" color="text.secondary">
                          {' '}
                          · you
                        </Typography>
                      ) : null}
                      <Typography component="span" color="text.secondary">
                        {' '}
                        · {member.role}
                      </Typography>
                    </Typography>
                    <Stack direction="row" spacing={1.25} useFlexGap sx={{ alignItems: 'center', flexShrink: 0 }}>
                      <Chip
                        size="small"
                        label={member.online ? 'online' : 'offline'}
                        color={member.online ? 'primary' : 'default'}
                        variant="outlined"
                      />
                      {isAdmin && !isSelf ? (
                        <Button
                          type="button"
                          size="small"
                          color="error"
                          variant="contained"
                          disabled={pending}
                          onClick={() => onRemoveMember(member)}
                        >
                          Remove
                        </Button>
                      ) : null}
                    </Stack>
                  </Box>
                )
              })}
            </Stack>
          </Box>

          <Box sx={sectionSx}>
            <Typography variant="h6" component="h2" sx={{ m: 0, fontSize: '1.05rem' }}>
              Game
            </Typography>
            {game && !gameOver ? (
              <GamePanel
                game={game}
                hand={hand}
                me={me}
                watchOnly={isSpectator}
                pending={pending}
                onPlayCards={onPlayCards}
                onPassTurn={onPassTurn}
                onChallenge={onChallenge}
              />
            ) : (
              <>
                {gameOver && game ? <WinnersSummary game={game} /> : null}
                <Typography color="text.secondary">
                  Needs {MIN_PLAYERS}–4 seated players, all online. Deal {MIN_CARDS_PER_PLAYER}–
                  {playerCount >= MIN_PLAYERS ? cardsMax : '…'} cards each from one deck.
                </Typography>
                {isAdmin ? (
                  <Stack spacing={1.25} useFlexGap>
                    <FormControl fullWidth size="small" disabled={pending || playerCount < MIN_PLAYERS}>
                      <InputLabel id="cards-per-player-label">Cards per player</InputLabel>
                      <Select
                        labelId="cards-per-player-label"
                        label="Cards per player"
                        value={cardsPerPlayer}
                        onChange={(event) => setCardsPerPlayer(Number(event.target.value))}
                        sx={{ bgcolor: '#fffdf8' }}
                      >
                        {Array.from(
                          { length: Math.max(0, cardsMax - MIN_CARDS_PER_PLAYER + 1) },
                          (_, index) => MIN_CARDS_PER_PLAYER + index,
                        ).map((value) => (
                          <MenuItem key={value} value={value}>
                            {value}
                          </MenuItem>
                        ))}
                      </Select>
                    </FormControl>
                    <Button
                      type="button"
                      variant="contained"
                      disabled={pending || !canStart}
                      onClick={() => onStartGame(cardsPerPlayer)}
                    >
                      {pending ? 'Starting…' : gameOver ? 'Restart game' : 'Start game'}
                    </Button>
                    {!canStart ? (
                      <Typography color="text.secondary">
                        {playerCount < MIN_PLAYERS
                          ? `Waiting for players (${playerCount}/${MIN_PLAYERS})`
                          : !allPlayersOnline
                            ? 'All players must be online'
                            : 'Cannot start yet'}
                      </Typography>
                    ) : null}
                  </Stack>
                ) : (
                  <Typography color="text.secondary">
                    {gameOver
                      ? 'Game over — waiting for admin to restart.'
                      : 'Waiting for admin to start the game.'}
                  </Typography>
                )}
              </>
            )}
          </Box>

          <Stack direction="row" spacing={1.25} useFlexGap sx={{ flexWrap: 'wrap' }}>
            {isAdmin ? (
              room.locked ? (
                <Button type="button" variant="contained" disabled={pending} onClick={onUnlock}>
                  Unlock
                </Button>
              ) : (
                <Button type="button" variant="contained" disabled={pending} onClick={onLock}>
                  Lock
                </Button>
              )
            ) : null}
            <Button
              type="button"
              variant="contained"
              color="secondary"
              disabled={pending}
              onClick={onLeave}
            >
              Leave room
            </Button>
          </Stack>
          {isAdmin && game ? (
            <Typography color="text.secondary">
              {room.locked
                ? 'Locked — no one can join (including spectators).'
                : 'Unlocked — newcomers can spectate only while the game runs.'}
            </Typography>
          ) : null}

          <Box sx={sectionSx}>
            <Typography variant="h6" component="h2" sx={{ m: 0, fontSize: '1.05rem' }}>
              Danger zone
            </Typography>
            <Button
              type="button"
              color="error"
              variant="contained"
              disabled={pending}
              onClick={onDelete}
            >
              Delete room (super admin)
            </Button>
          </Box>
        </Paper>

        <Paper
          component="aside"
          aria-label="Room feed"
          sx={{
            display: 'grid',
            gridTemplateRows: 'auto 1fr auto',
            gap: 1.5,
            minHeight: { xs: 280, md: 420 },
            maxHeight: { xs: 360, md: 'min(70vh, 640px)' },
            width: '100%',
            p: 2.5,
            borderRadius: 2,
            boxShadow: '0 18px 40px rgb(0 0 0 / 25%)',
          }}
        >
          <Box>
            <Typography variant="h6" component="h2" sx={{ m: 0, fontSize: '1.05rem' }}>
              Feed
            </Typography>
            <Typography variant="caption" color="text.secondary">
              Live only — last 50, includes system notices
            </Typography>
          </Box>

          <Box
            component="ul"
            ref={feedLogRef}
            sx={{
              listStyle: 'none',
              m: 0,
              p: 1.25,
              overflowY: 'auto',
              display: 'grid',
              gap: 1.25,
              alignContent: 'start',
              bgcolor: '#fffdf8',
              border: 1,
              borderColor: 'divider',
              borderRadius: 1,
            }}
          >
            {feedItems.length === 0 ? (
              <Box component="li">
                <Typography color="text.secondary" variant="body2">
                  No messages yet.
                </Typography>
              </Box>
            ) : (
              feedItems.map((message) => (
                <Box component="li" key={message.id}>
                  {message.kind === 'system' ? (
                    <Stack direction="row" spacing={1} useFlexGap sx={{ justifyContent: 'space-between', alignItems: 'baseline' }}>
                      <Typography variant="body2" color="text.secondary" sx={{ fontStyle: 'italic' }}>
                        {message.text}
                      </Typography>
                      <Typography
                        component="time"
                        dateTime={message.createdAt}
                        variant="caption"
                        color="text.secondary"
                        sx={{ flexShrink: 0 }}
                      >
                        {formatFeedTime(message.createdAt)}
                      </Typography>
                    </Stack>
                  ) : (
                    <Stack direction="row" spacing={0.5} useFlexGap sx={{ flexWrap: 'wrap', alignItems: 'baseline', wordBreak: 'break-word' }}>
                      <Typography component="span" sx={{ fontWeight: 700, color: '#8a6a2f' }}>
                        {message.displayName || `${message.actorType}:${message.actorId}`}:
                      </Typography>
                      <Typography component="span" variant="body2" sx={{ flex: '1 1 auto' }}>
                        {message.text}
                      </Typography>
                      <Typography
                        component="time"
                        dateTime={message.createdAt}
                        variant="caption"
                        color="text.secondary"
                        sx={{ ml: 'auto', flexShrink: 0 }}
                      >
                        {formatFeedTime(message.createdAt)}
                      </Typography>
                    </Stack>
                  )}
                </Box>
              ))
            )}
          </Box>

          {feedError ? <Alert severity="error">{feedError}</Alert> : null}

          <Box
            component="form"
            onSubmit={submitFeedItem}
            sx={{ display: 'grid', gridTemplateColumns: '1fr auto', gap: 1, alignItems: 'center' }}
          >
            <TextField
              type="text"
              name="feed"
              slotProps={{ htmlInput: { maxLength: 500 } }}
              placeholder="Say something…"
              value={draft}
              onChange={(event) => setDraft(event.target.value)}
              disabled={sending}
              autoComplete="off"
            />
            <Button type="submit" variant="contained" disabled={sending || !draft.trim()}>
              {sending ? '…' : 'Send'}
            </Button>
          </Box>
        </Paper>
      </Box>

      <Stack
        spacing={1}
        useFlexGap
        sx={{
          position: 'fixed',
          right: 16,
          bottom: 16,
          zIndex: 20,
          width: 'min(calc(100% - 32px), 280px)',
        }}
        aria-live="polite"
      >
        {toasts.map((toast) => (
          <Alert
            key={toast.id}
            severity="info"
            variant="filled"
            sx={{ bgcolor: '#1c1915', color: '#f6f1e7' }}
          >
            {toast.text}
          </Alert>
        ))}
      </Stack>
    </Box>
  )
}

function useActionCountdown(actionDeadlineAt: string | null | undefined) {
  const [remainingSeconds, setRemainingSeconds] = useState<number | null>(null)

  useEffect(() => {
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
  }, [actionDeadlineAt])

  return remainingSeconds
}

function winnerKeys(game: Game) {
  return Array.isArray(game?.winners)
    ? game.winners.map((actor) => actorKey(actor.actorType, actor.actorId))
    : []
}

function WinnersSummary({ game }: { game: Game }) {
  const winners = winnerKeys(game)
  const players = Array.isArray(game.players) ? game.players : []
  const labels = winners.map((key) => {
    const player = players.find((p) => actorKey(p.actorType, p.actorId) === key)
    return player?.displayName || key
  })
  return (
    <Box sx={sectionSx}>
      <Typography>Game over</Typography>
      {labels.length === 0 ? (
        <Typography color="text.secondary">No winners recorded.</Typography>
      ) : (
        <Stack spacing={1} useFlexGap component="ol" sx={{ listStyle: 'none', m: 0, p: 0 }}>
          {labels.map((label, index) => (
            <Box key={`${label}-${index}`} component="li" sx={memberRowSx}>
              <Typography component="span">
                #{index + 1} {label}
              </Typography>
            </Box>
          ))}
        </Stack>
      )}
    </Box>
  )
}

type GamePanelProps = {
  game: Game
  hand: PlayingCard[]
  me: Actor | null
  watchOnly?: boolean
  pending: boolean
  onPlayCards?: (cards: PlayingCard[], declaredRank?: string) => void
  onPassTurn?: () => void
  onChallenge?: () => void
}

function GamePanel({
  game,
  hand,
  me,
  watchOnly = false,
  pending,
  onPlayCards,
  onPassTurn,
  onChallenge,
}: GamePanelProps) {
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
  const outKeys = new Set(winnerKeys(game))
  const seatedPlayer =
    myKey != null &&
    Array.isArray(game.players) &&
    game.players.some(
      (player) =>
        actorKey(player.actorType, player.actorId) === myKey && player.status !== 'OUT',
    )
  const isSpectator = watchOnly || !seatedPlayer
  const isMyTurn = !isSpectator && myKey != null && myKey === currentKey
  const isNewRound = game.roundStatus === 'NEW_ROUND'
  const canPass = isMyTurn && !isNewRound
  const showChallenge =
    !isSpectator && !isNewRound && (game.pileCardCount ?? 0) > 0 && lastPlayKey != null
  const isLastPlayActor = myKey != null && lastPlayKey != null && myKey === lastPlayKey
  const canChallenge = showChallenge && !isLastPlayActor
  const players = Array.isArray(game.players) ? game.players : []
  const [selected, setSelected] = useState<number[]>([])
  const [declaredRank, setDeclaredRank] = useState(game.declaredRank || 'ACE')
  const remainingSeconds = useActionCountdown(game.actionDeadlineAt)

  useEffect(() => {
    setSelected([])
    if (game.declaredRank) {
      setDeclaredRank(game.declaredRank)
    }
  }, [game.revision, game.declaredRank, hand])

  function cardKey(card: PlayingCard, index: number) {
    return `${card.rank}-${card.suit}-${index}`
  }

  function toggleCard(index: number) {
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

  function submitPlay(event: FormEvent) {
    event.preventDefault()
    if (selected.length === 0 || pending) {
      return
    }
    const cards = selected.map((index) => hand[index]).filter(Boolean)
    onPlayCards?.(cards, isNewRound ? declaredRank : undefined)
  }

  return (
    <div className="game-panel">
      <Typography>
        {game.status}
        {game.roundStatus ? ` · ${game.roundStatus}` : ''}
        {game.declaredRank ? ` · claim ${formatRank(game.declaredRank)}` : ''}
        {' · '}
        pile {game.pileCardCount ?? 0}
        {game.lastPlayCardCount ? ` · last +${game.lastPlayCardCount}` : ''}
        {game.outOfPlayCount && game.outOfPlayCount > 0
          ? ` · ${game.outOfPlayCount} out of play`
          : ''}
      </Typography>
      {remainingSeconds != null ? (
        <Typography
          color={remainingSeconds <= 5 ? 'text.primary' : 'text.secondary'}
          aria-live="polite"
        >
          {isNewRound ? 'Lead must open' : 'Action'} in {remainingSeconds}s
          {game.turnTimeoutSeconds ? ` / ${game.turnTimeoutSeconds}s` : ''}
        </Typography>
      ) : null}
      {isSpectator ? (
        <Typography color="text.secondary">
          Spectating — public table only (no hand, no plays).
        </Typography>
      ) : (
        <Typography color={isMyTurn ? 'text.primary' : 'text.secondary'}>
          {isMyTurn
            ? isNewRound
              ? 'Your turn — open with 1–4 cards and a declared rank.'
              : 'Your turn — play 1–4 cards or pass.'
            : showChallenge
              ? isLastPlayActor
                ? 'Others may challenge your last play.'
                : 'You can challenge the last play.'
              : 'Not your turn.'}
        </Typography>
      )}
      {outKeys.size > 0 ? (
        <Typography color="text.secondary">
          Winners so far:{' '}
          {winnerKeys(game)
            .map((key) => {
              const player = players.find((p) => actorKey(p.actorType, p.actorId) === key)
              return player?.displayName || key
            })
            .join(', ')}
        </Typography>
      ) : null}
      <Stack spacing={1} useFlexGap component="ul" sx={{ listStyle: 'none', m: 0, p: 0 }}>
        {players.map((player) => {
          const key = actorKey(player.actorType, player.actorId)
          return (
            <Box key={key} component="li" sx={memberRowSx}>
              <Typography component="span">
                {player.displayName || key}
                {myKey === key ? (
                  <Typography component="span" color="text.secondary">
                    {' '}
                    · you
                  </Typography>
                ) : null}
                {leadKey === key ? (
                  <Typography component="span" color="text.secondary">
                    {' '}
                    · lead
                  </Typography>
                ) : null}
                {currentKey === key ? (
                  <Typography component="span" color="text.secondary">
                    {' '}
                    · turn
                  </Typography>
                ) : null}
                {pendingEmptyKey === key ? (
                  <Typography component="span" color="text.secondary">
                    {' '}
                    · pending out
                  </Typography>
                ) : null}
              </Typography>
              <Stack direction="row" spacing={1.25} useFlexGap sx={{ alignItems: 'center', flexShrink: 0 }}>
                <Chip size="small" label={player.status} variant="outlined" />
                <Typography color="text.secondary" variant="body2">
                  {player.cardCount} cards
                </Typography>
              </Stack>
            </Box>
          )
        })}
      </Stack>
      {isSpectator ? null : (
        <>
          <div className="hand">
            <h3 className="hand__title">Your hand</h3>
            {hand.length === 0 ? (
              <Typography color="text.secondary">No cards left.</Typography>
            ) : (
              <ul className="hand__cards">
                {hand.map((card, index) => {
                  const active = selected.includes(index)
                  return (
                    <li key={cardKey(card, index)}>
                      <button
                        type="button"
                        className={active ? 'playing-card playing-card--selected' : 'playing-card'}
                        disabled={pending}
                        onClick={() => toggleCard(index)}
                      >
                        <span className="playing-card__rank">{formatRank(card.rank)}</span>
                        <span className="playing-card__suit">{formatSuit(card.suit)}</span>
                      </button>
                    </li>
                  )
                })}
              </ul>
            )}
          </div>
          <Box component="form" onSubmit={submitPlay} sx={{ display: 'grid', gap: 1.25 }}>
            {isNewRound ? (
              <FormControl fullWidth size="small" disabled={pending}>
                <InputLabel id="declared-rank-label">Declared rank</InputLabel>
                <Select
                  labelId="declared-rank-label"
                  label="Declared rank"
                  value={declaredRank}
                  onChange={(event) => setDeclaredRank(event.target.value)}
                  sx={{ bgcolor: '#fffdf8' }}
                >
                  {RANKS.map((rank) => (
                    <MenuItem key={rank} value={rank}>
                      {formatRank(rank)}
                    </MenuItem>
                  ))}
                </Select>
              </FormControl>
            ) : (
              <Typography color="text.secondary">
                Claiming {formatRank(game.declaredRank)}
              </Typography>
            )}
            <Stack direction="row" spacing={1.25} useFlexGap sx={{ flexWrap: 'wrap' }}>
              <Button
                type="submit"
                variant="contained"
                disabled={pending || selected.length === 0 || hand.length === 0}
              >
                {pending ? 'Playing…' : `Play ${selected.length || ''} card(s)`}
              </Button>
              {canPass ? (
                <Button
                  type="button"
                  variant="contained"
                  color="secondary"
                  disabled={pending}
                  onClick={() => onPassTurn?.()}
                >
                  {pending ? '…' : 'Pass'}
                </Button>
              ) : null}
              {showChallenge ? (
                <Button
                  type="button"
                  color="error"
                  variant="contained"
                  disabled={pending || !canChallenge}
                  title={isLastPlayActor ? 'Cannot challenge your own play' : undefined}
                  onClick={() => onChallenge?.()}
                >
                  {pending ? '…' : 'Challenge'}
                </Button>
              ) : null}
            </Stack>
          </Box>
        </>
      )}
    </div>
  )
}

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

function formatFeedTime(value: string | undefined) {
  if (!value) {
    return ''
  }
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) {
    return ''
  }
  return date.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
}
