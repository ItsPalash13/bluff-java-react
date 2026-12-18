import { useCallback, useEffect, useRef, useState, type FormEvent } from 'react'
import { useLocation, useNavigate, useParams } from 'react-router-dom'
import * as actorApi from '../../api/actor'
import * as gameApi from '../../api/game'
import { ApiError } from '../../api/http'
import { joinRoomErrorMessage } from '../../api/roomErrors'
import * as roomsApi from '../../api/rooms'
import { useAuth } from '../../auth/useAuth'
import type { Toast } from '../../components/ToastStack'
import { allowsAnonymous } from '../../config'
import { getAvatarImageId, setAvatarImageId } from '../../guest/avatarPreference'
import { getDisplayName, resolveDisplayName } from '../../guest/displayName'
import { actorKey } from '../../lib/actorKey'
import { errorMessage } from '../../lib/errorMessage'
import { playClick, playPutCards } from '../../sounds/sfx'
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
} from '../../types'
import type { ChallengeResultInfo } from './game/ChallengeResultPopup'
import type { SpeechBubbleState } from './RoomSession'

const SPEECH_MS = 3000

type LocationState = {
  room?: Room
}

export function useRoomSession() {
  const { roomCode: roomCodeParam } = useParams()
  const roomCode = (roomCodeParam || '').toLowerCase()
  const location = useLocation()
  const navigate = useNavigate()
  const { user, ready } = useAuth()
  const locationRoom = (location.state as LocationState | null)?.room
  const [room, setRoom] = useState<Room | null>(locationRoom ?? null)
  const [me, setMe] = useState<Actor | null>(null)
  const [nameDraft, setNameDraft] = useState(() => getDisplayName() || '')
  const [avatarDraft, setAvatarDraft] = useState(() => getAvatarImageId())
  const [error, setError] = useState('')
  const [pending, setPending] = useState(false)
  const [loading, setLoading] = useState(!locationRoom)
  const [toasts, setToasts] = useState<Toast[]>([])
  const [speechBubbles, setSpeechBubbles] = useState<SpeechBubbleState[]>([])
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
    const self = meRef.current
    const isSelf = (ref: ActorRef) =>
      Boolean(self && ref.actorType === self.type && ref.actorId === self.id)
    return bluffCaught
      ? {
          bluffCaught: true,
          winnerName: challengerName,
          loserName: accusedName,
          winnerIsYou: isSelf(challenger),
          loserIsYou: isSelf(accused),
          winnerAvatarImageId: challengerPlayer?.avatarImageId,
          loserAvatarImageId: accusedPlayer?.avatarImageId,
          cards,
        }
      : {
          bluffCaught: false,
          winnerName: accusedName,
          loserName: challengerName,
          winnerIsYou: isSelf(accused),
          loserIsYou: isSelf(challenger),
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
      // User chat bubbles off while chat compose is disabled; keep system notices.
      if (event.type === 'FEED_ITEM_ADDED') {
        return
      }
      if (event.type === 'FEED_SYSTEM_ITEM') {
        showPlayerSpeech({
          id: event.messageId || `feed-${Date.now()}`,
          roomCode: event.roomCode,
          kind: event.kind || 'system',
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
    } catch {
      // Still leave locally if the API is down / unreachable.
    }
    setRoom(null)
    setGame(null)
    setHand([])
    setSpeechBubbles([])
    setPending(false)
    navigate('/', { replace: true })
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

  async function onUpdateProfile(displayName: string, avatarImageId: string) {
    const name = resolveDisplayName(displayName)
    setNameDraft(name)
    const avatar = setAvatarImageId(avatarImageId)
    setAvatarDraft(avatar)
    playClick()
    setError('')
    setPending(true)
    try {
      applyRoom(await roomsApi.updateProfile(roomCode, name, avatar))
      return true
    } catch (err) {
      setError(errorMessage(err, 'Could not update profile'))
      return false
    } finally {
      setPending(false)
    }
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

  function setAvatarDraftAndPersist(id: string) {
    setAvatarDraft(setAvatarImageId(id))
  }

  return {
    roomCode,
    ready,
    user,
    isGuest,
    room,
    me,
    nameDraft,
    setNameDraft,
    avatarDraft,
    setAvatarDraftAndPersist,
    error,
    pending,
    loading,
    toasts,
    speechBubbles,
    game,
    hand,
    challengeResult,
    setChallengeResult,
    applyRoom,
    handleSocketEvent,
    leaveToJoinAfterReconnectFailure,
    leaveAfterRoomDenied,
    dismissFinishedGame,
    onJoin,
    onLeave,
    onRemoveMember,
    onUpdateProfile,
    onStartGame,
    onPlayCards,
    onPassTurn,
    onChallenge,
    showPlayerSpeech,
    run,
  }
}
