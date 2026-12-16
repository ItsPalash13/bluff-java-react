import { useCallback, useEffect, useLayoutEffect, useRef, useState, type FormEvent } from 'react'
import { createPortal } from 'react-dom'
import { Link as RouterLink, useLocation, useNavigate, useParams } from 'react-router-dom'
import {
  Alert,
  Avatar,
  Box,
  Button,
  Fab,
  FormControl,
  IconButton,
  InputLabel,
  Link,
  MenuItem,
  Paper,
  Select,
  Stack,
  TextField,
  Tooltip,
  Typography,
} from '@mui/material'
import ArrowBackIosNewIcon from '@mui/icons-material/ArrowBackIosNew'
import CloseIcon from '@mui/icons-material/Close'
import InfoOutlinedIcon from '@mui/icons-material/InfoOutlined'
import ContentCopyIcon from '@mui/icons-material/ContentCopy'
import SendIcon from '@mui/icons-material/Send'
import ChatBubbleIcon from '../components/ChatBubbleIcon'
import SpeechBubble from '../components/SpeechBubble'
import * as actorApi from '../api/actor'
import * as gameApi from '../api/game'
import { ApiError } from '../api/http'
import { joinRoomErrorMessage } from '../api/roomErrors'
import * as roomsApi from '../api/rooms'
import { useAuth } from '../auth/useAuth'
import AvatarPicker from '../components/AvatarPicker'
import ThemePicker from '../components/ThemePicker'
import UtilityMenu from '../components/UtilityMenu'
import ChallengeResultPopup, {
  type ChallengeResultInfo,
} from '../components/game/ChallengeResultPopup'
import GamePodiumPopup from '../components/game/GamePodiumPopup'
import GameTable from '../components/game/GameTable'
import { useIsPhoneLayout } from '../components/game/handFan'
import { allowsAnonymous } from '../config'
import {
  avatarUrl,
  themePanelSx,
  themeSectionSx,
  themeSurfaceSx,
} from '../gameThemes'
import { useGameTheme } from '../gameThemes/GameThemeProvider'
import { getAvatarImageId, setAvatarImageId } from '../guest/avatarPreference'
import { getDisplayName, resolveDisplayName } from '../guest/displayName'
import { playClick, playPutCards } from '../sounds/sfx'
import type {
  Actor,
  ActorRef,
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
const MIN_CARDS_PER_PLAYER = 7
/** Hand sizes in the lobby dropdown (13, 26, … up to floor(52 / players)). */
const CARDS_PER_PLAYER_STEP = 13
const DECK_SIZE = 52

const screenLayoutSx = {
  display: 'grid',
  placeItems: 'center',
  p: 3,
}

type Toast = { id: number; text: string }

type SpeechBubble = {
  id: string
  actorKey: string
  text: string
}

const SPEECH_MS = 3000

type LocationState = {
  room?: Room
}

function actorKey(type: string, id: string) {
  return `${type}:${id}`
}

function seatedMembers(members: RoomMember[]) {
  return members.filter((member) => member.role !== 'SPECTATOR')
}

function seatTag(member: RoomMember) {
  if (member.role === 'SPECTATOR') return 'watching'
  if (member.role === 'ROOM_ADMIN' || member.role === 'ADMIN') return 'host'
  return 'player'
}

function maxCardsPerPlayer(playerCount: number) {
  return Math.floor(DECK_SIZE / playerCount)
}

/**
 * Hand sizes: always 7, multiples of 13 that fit, and floor(52 / players).
 * e.g. 3 players → 7, 13, 17.
 */
function handSizeOptions(playerCount: number) {
  const count = Math.min(Math.max(playerCount, MIN_PLAYERS), 4)
  const max = maxCardsPerPlayer(count)
  const sizes = new Set<number>()
  if (MIN_CARDS_PER_PLAYER <= max) {
    sizes.add(MIN_CARDS_PER_PLAYER)
  }
  for (let size = CARDS_PER_PLAYER_STEP; size <= max; size += CARDS_PER_PLAYER_STEP) {
    sizes.add(size)
  }
  sizes.add(max)
  return [...sizes].sort((a, b) => a - b)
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
  const { theme } = useGameTheme()
  const screenSx = { ...themeSurfaceSx(theme, 'room'), ...screenLayoutSx }
  const paperSx = themePanelSx(theme)
  const locationRoom = (location.state as LocationState | null)?.room
  const [room, setRoom] = useState<Room | null>(locationRoom ?? null)
  const [me, setMe] = useState<Actor | null>(null)
  const [nameDraft, setNameDraft] = useState(() => getDisplayName() || '')
  const [avatarDraft, setAvatarDraft] = useState(() => getAvatarImageId())
  const [error, setError] = useState('')
  const [pending, setPending] = useState(false)
  const [loading, setLoading] = useState(!locationRoom)
  const [toasts, setToasts] = useState<Toast[]>([])
  const [speechBubbles, setSpeechBubbles] = useState<SpeechBubble[]>([])
  const [game, setGame] = useState<Game | null>(null)
  const [hand, setHand] = useState<PlayingCard[]>([])
  const [challengeResult, setChallengeResult] = useState<ChallengeResultInfo | null>(null)
  const revisionRef = useRef(room?.revision ?? 0)
  const toastIdRef = useRef(0)
  const meRef = useRef<Actor | null>(null)
  const gameRef = useRef<Game | null>(null)

  useEffect(() => {
    gameRef.current = game
  }, [game])

  function findPlayer(players: Game['players'], ref: ActorRef | null | undefined) {
    if (!ref) {
      return null
    }
    const key = actorKey(ref.actorType, ref.actorId)
    return (players || []).find((p) => actorKey(p.actorType, p.actorId) === key) || null
  }

  function playerLabel(players: Game['players'], ref: ActorRef | null | undefined) {
    if (!ref) {
      return 'Unknown'
    }
    const player = findPlayer(players, ref)
    return player?.displayName || actorKey(ref.actorType, ref.actorId)
  }

  function buildChallengeResult(event: RoomEvent): ChallengeResultInfo | null {
    const challenger = event.subject
    const accused = event.related || gameRef.current?.lastPlayActor || null
    if (!challenger || !accused) {
      return null
    }
    const bluffCaught = event.reason === 'BLUFF_CAUGHT'
    const players = event.game?.players || gameRef.current?.players || []
    const challengerPlayer = findPlayer(players, challenger)
    const accusedPlayer = findPlayer(players, accused)
    const challengerName = challengerPlayer?.displayName || playerLabel(players, challenger)
    const accusedName = accusedPlayer?.displayName || playerLabel(players, accused)
    const cards = Array.isArray(event.cards) ? event.cards : []
    return bluffCaught
      ? {
          bluffCaught: true,
          winnerName: challengerName,
          loserName: accusedName,
          winnerAvatarImageId: challengerPlayer?.avatarImageId,
          loserAvatarImageId: accusedPlayer?.avatarImageId,
          cards,
        }
      : {
          bluffCaught: false,
          winnerName: accusedName,
          loserName: challengerName,
          winnerAvatarImageId: accusedPlayer?.avatarImageId,
          loserAvatarImageId: challengerPlayer?.avatarImageId,
          cards,
        }
  }

  const applyGame = useCallback((payload: GamePayload | null | undefined) => {
    if (!payload?.game) {
      setGame(null)
      setHand([])
      return
    }
    const next = payload.game
    const finished = next.status === 'FINISHED' || next.status === 'ABORTED'
    if (finished) {
      const prev = gameRef.current
      // Only ignore finished snapshots when we never had a live game this session
      // (late join / refresh). Keep finished if we just ended or already showing it —
      // a follow-up GAME_ENDED must not wipe the podium snapshot.
      if (prev == null) {
        setGame(null)
        setHand([])
        return
      }
    }
    setGame(next)
    if (payload.hand !== undefined) {
      setHand(Array.isArray(payload.hand) ? payload.hand : [])
    } else if (finished) {
      setHand([])
    }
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
    setSpeechBubbles([])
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

  const showPlayerSpeech = useCallback((message: FeedItem) => {
    const text = message?.text?.trim()
    if (!text) {
      return
    }
    let key =
      message.actorType && message.actorId
        ? actorKey(message.actorType, message.actorId)
        : null
    if (!key && message.displayName) {
      const name = message.displayName.trim().toLowerCase()
      const fromGame = gameRef.current?.players?.find(
        (player) => (player.displayName || '').trim().toLowerCase() === name,
      )
      if (fromGame) {
        key = actorKey(fromGame.actorType, fromGame.actorId)
      }
    }
    if (!key) {
      return
    }
    const id = message.id || `speech-${key}-${Date.now()}`
    setSpeechBubbles((prev) => [
      ...prev.filter((bubble) => bubble.actorKey !== key && bubble.id !== id),
      { id, actorKey: key, text },
    ])
    window.setTimeout(() => {
      setSpeechBubbles((prev) => prev.filter((bubble) => bubble.id !== id))
    }, SPEECH_MS)
  }, [])

  /**
   * WS room payloads use RoomResponse.from(view, null) so `admin` is always false.
   * Derive viewer-admin from promoted admin actor, member roles, or a trusted HTTP `admin: true`.
   */
  const resolveViewerAdmin = useCallback(
    (next: Room, eventAdmin?: RoomMember | null, previousAdmin?: boolean) => {
      const self = meRef.current
      // ADMIN_CHANGED carries the promoted actor — trust it over stale member roles.
      if (self && eventAdmin) {
        return eventAdmin.actorType === self.type && eventAdmin.actorId === self.id
      }
      if (self && Array.isArray(next.members)) {
        const membership = next.members.find(
          (member) => member.actorType === self.type && member.actorId === self.id,
        )
        if (membership) {
          return membership.role === 'ROOM_ADMIN' || membership.role === 'ADMIN'
        }
      }
      // WS broadcasts always send admin:false; only an HTTP true is authoritative here.
      if (next.admin === true) {
        return true
      }
      return Boolean(previousAdmin)
    },
    [],
  )

  const applyRoom = useCallback(
    (next: Room | null | undefined, eventAdmin?: RoomMember | null) => {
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
        admin: resolveViewerAdmin(next, eventAdmin, prev?.admin),
      }))
    },
    [resolveViewerAdmin],
  )

  const refreshRoom = useCallback(async () => {
    try {
      const latest = await roomsApi.getRoom(roomCode)
      applyRoom(latest)
    } catch {
      // Keep last known room if refresh fails.
    }
  }, [applyRoom, roomCode])

  const handleSocketEvent = useCallback(
    (event: RoomEvent) => {
      if (!event || (event.roomCode && event.roomCode.toLowerCase() !== roomCode)) {
        return
      }

      // Chat / action notices must not be filtered by room revision (feed events omit it).
      if (event.type === 'FEED_ITEM_ADDED' || event.type === 'FEED_SYSTEM_ITEM') {
        showPlayerSpeech({
          id: event.messageId || `feed-${Date.now()}`,
          roomCode: event.roomCode,
          kind: event.kind || (event.type === 'FEED_SYSTEM_ITEM' ? 'system' : 'user'),
          actorType: event.actorType,
          actorId: event.actorId,
          displayName: event.displayName,
          text: event.text,
          createdAt: event.createdAt,
        })
        return
      }

      if (typeof event.revision === 'number' && event.revision < revisionRef.current) {
        return
      }
      if (event.revision != null) {
        revisionRef.current = Math.max(revisionRef.current, event.revision)
      }

      const mergeEventRoom = (eventRoom: Room | undefined, eventAdmin?: RoomMember | null) => {
        if (eventRoom) {
          applyRoom(eventRoom, eventAdmin)
        }
      }

      switch (event.type) {
        case 'ROOM_SNAPSHOT':
        case 'ROOM_UPDATED':
          mergeEventRoom(event.room)
          break
        case 'MEMBER_JOINED':
        case 'MEMBER_DISCONNECTED':
        case 'MEMBER_RECONNECTED':
          mergeEventRoom(event.room)
          break
        case 'ADMIN_CHANGED':
          mergeEventRoom(event.room, event.admin)
          // HTTP room view has the correct viewer-admin flag; also re-pull private hand.
          void refreshRoom()
          void refreshGame().catch(() => {})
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
          mergeEventRoom(event.room, event.admin)
          void refreshRoom()
          void refreshGame().catch(() => {})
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
        case 'GAME_PASSED':
        case 'GAME_FLUSHED':
          if (event.game) {
            applyGame({ game: event.game })
          }
          void refreshGame().catch(() => {})
          break
        case 'GAME_CARDS_PLAYED': {
          const self = meRef.current
          const last = event.game?.lastPlayActor
          const playedBySelf =
            Boolean(self && last) &&
            self!.type === last!.actorType &&
            self!.id === last!.actorId
          // Local play already plays SFX in GameTable; only echo for others.
          if (!playedBySelf) {
            playPutCards()
          }
          if (event.game) {
            applyGame({ game: event.game })
          }
          void refreshGame().catch(() => {})
          break
        }
        case 'GAME_CHALLENGED': {
          const result = buildChallengeResult(event)
          if (result) {
            setChallengeResult(result)
          }
          if (event.game) {
            applyGame({ game: event.game })
          }
          void refreshGame().catch(() => {})
          break
        }
        case 'GAME_TURN_TIMEOUT':
          if (event.game) {
            applyGame({ game: event.game })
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
            applyGame({ game: event.game })
          } else {
            void refreshGame().catch(() => {})
          }
          if (event.type === 'GAME_PLAYER_REMOVED') {
            void refreshGame().catch(() => {})
            void refreshRoom()
          }
          break
        default:
          mergeEventRoom(event.room, event.admin)
      }
    },
    [applyGame, applyRoom, navigate, refreshGame, refreshRoom, roomCode, showPlayerSpeech],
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
    playClick()
    setError('')
    setPending(true)
    try {
      let displayName = getDisplayName()
      if (isGuest) {
        displayName = resolveDisplayName(nameDraft)
        setNameDraft(displayName)
        const actor = await actorApi.getMe()
        setMe(actor)
      } else {
        displayName = user?.name || displayName
      }
      const avatarImageId = setAvatarImageId(avatarDraft)
      const joined = asSpectator
        ? await roomsApi.spectateRoom(roomCode, displayName, avatarImageId)
        : await roomsApi.joinRoom(roomCode, displayName, avatarImageId)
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

  async function onStartGame(cardsPerPlayer: number) {
    playClick()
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
    setSpeechBubbles([])
    setError('Connection unstable — rejoin the room when ready.')
    navigate(`/${roomCode}`, { replace: true })
  }, [navigate, roomCode])

  const leaveAfterRoomDenied = useCallback(
    (_code: string, message: string) => {
      roomsApi.leaveRoom(roomCode).catch(() => {})
      setRoom(null)
      setGame(null)
      setHand([])
      setSpeechBubbles([])
      setError(message || 'Room is no longer available')
      navigate(`/${roomCode}`, { replace: true })
    },
    [navigate, roomCode],
  )

  const dismissFinishedGame = useCallback(() => {
    setGame(null)
    setHand([])
  }, [])

  if (!ready || loading) {
    return (
      <Box component="main" sx={screenSx}>
        <Typography color="common.white">Loading room…</Typography>
      </Box>
    )
  }

  if (!room) {
    const joinDisabled = pending || (!isGuest && !user)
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
              placeholder="Leave blank for a random name"
              autoFocus
            />
          ) : (
            <Typography>Playing as {user?.name}</Typography>
          )}

          <AvatarPicker
            value={avatarDraft}
            onChange={(id) => setAvatarDraft(setAvatarImageId(id))}
          />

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
      onRoomDenied={leaveAfterRoomDenied}
    >
      <RoomSession
        room={room}
        me={me}
        game={game}
        hand={hand}
        error={error}
        pending={pending}
        toasts={toasts}
        speechBubbles={speechBubbles}
        challengeResult={challengeResult}
        onClearChallengeResult={() => setChallengeResult(null)}
        onDismissFinishedGame={dismissFinishedGame}
        onLock={() => run(() => roomsApi.lockRoom(roomCode))}
        onUnlock={() => run(() => roomsApi.unlockRoom(roomCode))}
        onLeave={onLeave}
        onRemoveMember={onRemoveMember}
        onStartGame={onStartGame}
        onPlayCards={onPlayCards}
        onPassTurn={onPassTurn}
        onChallenge={onChallenge}
        onSpeechSent={(text) => {
          if (!me) {
            return
          }
          showPlayerSpeech({
            id: `local-${Date.now()}`,
            actorType: me.type,
            actorId: me.id,
            text,
          })
        }}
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
  speechBubbles: SpeechBubble[]
  challengeResult: ChallengeResultInfo | null
  onClearChallengeResult: () => void
  /** Drop finished game so lobby is a clean “start new game” table (under / after podium). */
  onDismissFinishedGame: () => void
  onLock: () => void
  onUnlock: () => void
  onLeave: () => void
  onRemoveMember: (member: RoomMember) => void
  onStartGame: (cardsPerPlayer: number) => void
  onPlayCards: (cards: PlayingCard[], declaredRank?: string) => void
  onPassTurn: () => void
  onChallenge: () => void
  onSpeechSent?: (text: string) => void
}

function RoomSession({
  room,
  me,
  game,
  hand,
  error,
  pending,
  toasts,
  speechBubbles,
  challengeResult,
  onClearChallengeResult,
  onDismissFinishedGame,
  onLock,
  onUnlock,
  onLeave,
  onRemoveMember,
  onStartGame,
  onPlayCards,
  onPassTurn,
  onChallenge,
  onSpeechSent,
}: RoomSessionProps) {
  const { fatal: socketFatal, sendFeedItem } = useRoomRealtime()
  const { theme } = useGameTheme()
  const isPhone = useIsPhoneLayout()
  const screenSx = { ...themeSurfaceSx(theme, 'room'), ...screenLayoutSx }
  const widePaperSx = themePanelSx(theme, { wide: true })
  const sectionSx = themeSectionSx(theme)
  const isAdmin = Boolean(room.admin)
  const speechByActor = Object.fromEntries(
    speechBubbles.map((bubble) => [bubble.actorKey, bubble.text]),
  )
  const members = Array.isArray(room.members) ? room.members : []
  const players = seatedMembers(members)
  const playerCount = players.length
  const cardsMax = playerCount >= MIN_PLAYERS ? maxCardsPerPlayer(playerCount) : MIN_CARDS_PER_PLAYER
  const handSizes = handSizeOptions(playerCount)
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
  const [composeOpen, setComposeOpen] = useState(false)
  const [composeError, setComposeError] = useState('')
  const [sending, setSending] = useState(false)

  useEffect(() => {
    if (!isPhone) {
      return
    }
    setComposeOpen(false)
    setComposeError('')
  }, [isPhone])
  const [cardsPerPlayer, setCardsPerPlayer] = useState(MIN_CARDS_PER_PLAYER)
  const [infoOpen, setInfoOpen] = useState(false)
  const infoRootRef = useRef<HTMLDivElement | null>(null)
  const [linkCopied, setLinkCopied] = useState(false)
  const [podiumOpen, setPodiumOpen] = useState(false)
  const [podiumGame, setPodiumGame] = useState<Game | null>(null)
  const sawLiveGameRef = useRef(false)
  const gameInProgress = Boolean(game && !gameOver)
  const showingPodium = Boolean(podiumGame && podiumOpen)

  // Track that this session played a live game (so late joiners never get a podium).
  useEffect(() => {
    if (game && !gameOver) {
      sawLiveGameRef.current = true
    }
    if (!game && !podiumGame) {
      sawLiveGameRef.current = false
    }
  }, [game, gameOver, podiumGame])

  // Snapshot + open lobby podium after challenge reveal (podium is lobby-only).
  useLayoutEffect(() => {
    if (!gameOver || !game) {
      return
    }
    if (!sawLiveGameRef.current) {
      return
    }
    if (challengeResult) {
      return
    }
    if (!podiumGame) {
      setPodiumGame(game)
    }
    setPodiumOpen(true)
    // Drop finished game so the lobby Deal / Start new game controls are live underneath.
    onDismissFinishedGame()
  }, [gameOver, game, challengeResult, podiumGame, onDismissFinishedGame])

  // New deal wipes any leftover podium.
  useEffect(() => {
    if (!gameInProgress) {
      return
    }
    setPodiumOpen(false)
    setPodiumGame(null)
  }, [gameInProgress])

  const dismissPodium = useCallback(() => {
    setPodiumOpen(false)
    // Keep podiumGame so the lobby still shows “Start new game” until the next deal.
  }, [])

  // Finished games leave the shell — lobby + podium (or Start new game after Back).
  const stayOnTable = Boolean(gameInProgress || challengeResult)
  const tableStatus = [
    room.locked ? 'Private table' : 'Open table',
    isAdmin ? 'you host' : null,
    isSpectator ? 'watching' : null,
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

  function submitSpeech(event: FormEvent) {
    event.preventDefault()
    const text = draft.trim()
    if (!text || sending) {
      return
    }
    setComposeError('')
    setSending(true)
    try {
      sendFeedItem(text)
      onSpeechSent?.(text)
      setDraft('')
      setComposeOpen(false)
    } catch (err) {
      setComposeError(errorMessage(err, 'Could not send'))
    } finally {
      setSending(false)
    }
  }

  const composeFormPaper = (
    <Paper
      component="form"
      onSubmit={submitSpeech}
      sx={{
        display: 'grid',
        gridTemplateColumns: '1fr auto',
        gap: 1,
        alignItems: 'center',
        width: 'min(320px, calc(100% - 24px))',
        p: 1.25,
        ...(theme.id === 'pixel-art'
          ? {
              borderRadius: 0,
              bgcolor: '#241810',
              border: `3px solid ${theme.accent}`,
              boxShadow: '4px 4px 0 rgb(0 0 0 / 85%)',
              '& .MuiOutlinedInput-root': {
                bgcolor: '#1a1210',
                color: theme.text,
                borderRadius: 0,
                '& fieldset': { borderColor: 'rgb(232 184 74 / 55%)', borderWidth: 2 },
              },
              '& .MuiInputBase-input': { color: theme.text },
              '& .MuiButton-contained': {
                borderRadius: 0,
                minWidth: 48,
                bgcolor: theme.namePlate,
                border: `2px solid ${theme.accent}`,
                color: theme.text,
              },
            }
          : {
              borderRadius: 2,
              boxShadow: '0 12px 28px rgb(0 0 0 / 30%)',
            }),
      }}
    >
      <TextField
        size="small"
        type="text"
        name="speech"
        placeholder="Say something…"
        value={draft}
        onChange={(event) => setDraft(event.target.value)}
        disabled={sending}
        autoComplete="off"
        autoFocus
        slotProps={{ htmlInput: { maxLength: 200 } }}
      />
      <Button type="submit" variant="contained" disabled={sending || !draft.trim()} aria-label="Send">
        {sending ? '…' : <SendIcon fontSize="small" />}
      </Button>
      {composeError ? (
        <Typography variant="caption" color="error" sx={{ gridColumn: '1 / -1' }}>
          {composeError}
        </Typography>
      ) : null}
    </Paper>
  )

  /**
   * In-game: portal upright above the system keyboard (CSS rotate cannot move the keyboard).
   * Target `.app-orient` (not `document.body`) so the form stays visible in browser fullscreen.
   */
  const composePortalHost =
    typeof document !== 'undefined'
      ? document.querySelector('.app-orient') || document.body
      : null
  const gameComposePortal =
    !isPhone && composeOpen && composePortalHost
      ? createPortal(
          <Box
            sx={{
              position: 'fixed',
              left: 0,
              right: 0,
              bottom: 0,
              zIndex: 10000,
              display: 'flex',
              justifyContent: 'center',
              p: 1.5,
              pb: 'max(12px, env(safe-area-inset-bottom))',
              pointerEvents: 'none',
              '& > *': { pointerEvents: 'auto', width: 'min(420px, 100%)' },
            }}
          >
            {composeFormPaper}
          </Box>,
          composePortalHost,
        )
      : null

  const lobbyComposeForm = !isPhone && composeOpen ? composeFormPaper : null

  const chatFab = isPhone ? null : (
    <Fab
      size="medium"
      color="inherit"
      aria-label={composeOpen ? 'Close message' : 'Send message'}
      aria-expanded={composeOpen}
      onClick={() => {
        setComposeError('')
        setComposeOpen((open) => !open)
      }}
      sx={{
        bgcolor: theme.panel,
        color: theme.text,
        border: `1px solid ${theme.panelBorder}`,
        boxShadow: '0 8px 20px rgb(0 0 0 / 40%)',
        '&:hover': {
          bgcolor: theme.panel,
          borderColor: theme.accent,
          color: theme.accent,
        },
      }}
    >
      {composeOpen ? <CloseIcon /> : <ChatBubbleIcon />}
    </Fab>
  )

  const toastStack = (inGame: boolean) => (
    <Stack
      spacing={1}
      useFlexGap
      className={inGame ? 'game-orient__toasts' : undefined}
      sx={
        inGame
          ? { width: 'min(280px, calc(100% - 32px))' }
          : {
              position: 'fixed',
              right: 16,
              bottom: composeOpen ? 140 : 80,
              zIndex: 20,
              width: 'min(calc(100% - 32px), 280px)',
            }
      }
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
  )

  /** Phone: empty (timer / sound / fullscreen are top-right). Desktop: chat + theme. */
  const gameCornerDock = isPhone ? null : (
    <Box className="game-orient__dock">
      {chatFab}
      <UtilityMenu>
        <ThemePicker />
      </UtilityMenu>
    </Box>
  )

  /** Lobby: chat at bottom-right; sound / fullscreen stay on the global top-right dock. */
  const lobbyComposeControls = (
    <Box className="page-corner-dock">
      {lobbyComposeForm}
      {isPhone ? null : (
        <>
          {chatFab}
          <UtilityMenu>
            <ThemePicker />
          </UtilityMenu>
        </>
      )}
    </Box>
  )

  const tableGame = game

  if (stayOnTable && tableGame) {
    return (
      <Box component="main" className="game-orient">
        {/* Relative shell so disablePortal dialogs cover / rotate with the table. */}
        <Box sx={{ position: 'relative', width: '100%', height: '100%' }}>
          <GameTable
            game={tableGame}
            hand={hand}
            me={me}
            watchOnly={isSpectator || Boolean(challengeResult) || gameOver}
            pending={pending || Boolean(challengeResult)}
            speechByActor={speechByActor}
            onPlayCards={onPlayCards}
            onPassTurn={onPassTurn}
            onChallenge={onChallenge}
            header={
              <IconButton
                className="game-table__back"
                aria-label="Leave room"
                disabled={pending}
                onClick={onLeave}
                sx={{
                  width: 40,
                  height: 40,
                  color: 'var(--gt-text)',
                  bgcolor: 'var(--gt-panel)',
                  border: '1px solid var(--gt-panel-border)',
                  boxShadow: '0 4px 12px rgb(0 0 0 / 35%)',
                  '&:hover': {
                    bgcolor: 'var(--gt-panel)',
                    borderColor: 'var(--gt-accent)',
                    color: 'var(--gt-accent)',
                  },
                }}
              >
                <ArrowBackIosNewIcon fontSize="small" />
              </IconButton>
            }
          />
          <ChallengeResultPopup result={challengeResult} onDone={onClearChallengeResult} />
          {gameCornerDock}
          {gameComposePortal}
          {toastStack(true)}
        </Box>
      </Box>
    )
  }

  return (
    <Box component="main" sx={{ ...screenSx, alignContent: 'center', justifyItems: 'center', position: 'relative' }}>
      <GamePodiumPopup game={podiumGame} open={showingPodium} onBack={dismissPodium} />
      <Link
        component={RouterLink}
        to="/"
        sx={{
          position: 'absolute',
          top: 16,
          left: 16,
          zIndex: 5,
          fontWeight: 800,
          color: theme.id === 'pixel-art' ? theme.accent : 'primary.main',
          textShadow: '0 1px 2px rgb(0 0 0 / 55%)',
        }}
      >
        Lobby
      </Link>

      <Paper sx={{ ...widePaperSx, width: 'min(100%, 560px)', position: 'relative' }} component="section">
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
                color: theme.id === 'pixel-art' ? theme.accent : 'text.secondary',
              }}
            >
              <InfoOutlinedIcon fontSize="small" />
            </IconButton>
            {infoOpen ? (
              <Paper
                elevation={8}
                sx={
                  theme.id === 'pixel-art'
                    ? {
                        position: 'absolute',
                        top: 'calc(100% + 6px)',
                        right: 0,
                        borderRadius: 0,
                        bgcolor: '#241810',
                        color: theme.text,
                        border: `2px solid ${theme.accent}`,
                        p: 1.5,
                        maxWidth: 280,
                        width: 'max-content',
                      }
                    : {
                        position: 'absolute',
                        top: 'calc(100% + 6px)',
                        right: 0,
                        p: 1.5,
                        maxWidth: 280,
                        width: 'max-content',
                      }
                }
              >
                <Stack spacing={0.75} useFlexGap>
                  <Typography variant="body2">{tableStatus}</Typography>
                  <Typography variant="body2">{dealHint}</Typography>
                  {!canStart || !isAdmin ? (
                    <Typography variant="body2">{waitHint}</Typography>
                  ) : null}
                </Stack>
              </Paper>
            ) : null}
          </Box>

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
                      // Fallback for older browsers / denied clipboard
                      window.prompt('Copy invite link', url)
                    }
                  }}
                  sx={{
                    color: theme.id === 'pixel-art' ? theme.accent : 'primary.main',
                    mt: 0.25,
                  }}
                >
                  <ContentCopyIcon fontSize="small" />
                </IconButton>
              </Tooltip>
            </Stack>
          </Box>

          {socketFatal ? (
            <Alert severity="error">
              Connection lost. Head back to the lobby and rejoin.
            </Alert>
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
                const label = memberLabel(member)
                const speech = speechByActor[key]
                const portrait = avatarUrl(member.avatarImageId)
                const canKick = isAdmin && !isSelf
                const ready = Boolean(member.online)
                return (
                  <Box
                    key={key}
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
                        sx={{
                          width: 72,
                          height: 72,
                          bgcolor: '#2f6b3a',
                          border: `3px solid ${ready ? '#3ecf6a' : '#e04545'}`,
                          boxShadow: ready
                            ? '0 0 0 2px rgb(62 207 106 / 25%)'
                            : '0 0 0 2px rgb(224 69 69 / 20%)',
                          '& img': { imageRendering: 'pixelated', objectFit: 'cover' },
                        }}
                      >
                        {(label || '?').slice(0, 1).toUpperCase()}
                      </Avatar>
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
                            borderRadius: theme.id === 'pixel-art' ? 0 : '50%',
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
                      component="span"
                      noWrap
                      title={label}
                      sx={{
                        maxWidth: 92,
                        fontWeight: 700,
                        fontSize: '0.8rem',
                        textAlign: 'center',
                        lineHeight: 1.2,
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
                )
              })}
            </Box>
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
                  sx={
                    theme.id === 'pixel-art'
                      ? {
                          bgcolor: '#1a1210',
                          color: theme.text,
                          borderRadius: 0,
                          '.MuiSelect-select': {
                            color: theme.text,
                            WebkitTextFillColor: theme.text,
                          },
                        }
                      : { bgcolor: '#fffdf8' }
                  }
                  MenuProps={{
                    // Must stay inside `.app-orient` or the list is invisible in browser fullscreen.
                    container: composePortalHost ?? undefined,
                    ...(theme.id === 'pixel-art'
                      ? {
                          PaperProps: {
                            sx: {
                              bgcolor: '#241810',
                              color: theme.text,
                              border: `2px solid ${theme.accent}`,
                              borderRadius: 0,
                            },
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
                      onClick={() => onStartGame(cardsPerPlayer)}
                      fullWidth
                    >
                      {pending
                        ? 'Dealing…'
                        : podiumGame
                          ? 'Start new game'
                          : 'Start game'}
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
            <Button
              type="button"
              variant="contained"
              color="secondary"
              disabled={pending}
              onClick={onLeave}
            >
              Leave
            </Button>
          </Stack>
        </Paper>

      {lobbyComposeControls}
      {toastStack(false)}
    </Box>
  )
}

