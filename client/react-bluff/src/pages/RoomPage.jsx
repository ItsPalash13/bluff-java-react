import { useCallback, useEffect, useRef, useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom'
import * as actorApi from '../api/actor'
import * as gameApi from '../api/game'
import { ApiError } from '../api/http'
import { joinRoomErrorMessage } from '../api/roomErrors'
import * as roomsApi from '../api/rooms'
import { useAuth } from '../auth/useAuth'
import { allowsAnonymous } from '../config'
import { getDisplayName, setDisplayName } from '../guest/displayName'
import RoomRealtimeProvider from '../ws/RoomRealtimeProvider'
import { useRoomRealtime } from '../ws/roomRealtimeContext'
import { memberLabel } from '../ws/roomSocket'

const MIN_PLAYERS = 2
const MIN_CARDS_PER_PLAYER = 5
const DECK_SIZE = 52

function actorKey(type, id) {
  return `${type}:${id}`
}

function seatedMembers(members) {
  return (Array.isArray(members) ? members : []).filter((member) => member.role !== 'SPECTATOR')
}

function maxCardsPerPlayer(playerCount) {
  return Math.floor(DECK_SIZE / playerCount)
}

export default function RoomPage() {
  const { roomCode: roomCodeParam } = useParams()
  const roomCode = (roomCodeParam || '').toUpperCase()
  const location = useLocation()
  const navigate = useNavigate()
  const { user, ready } = useAuth()
  const [room, setRoom] = useState(location.state?.room ?? null)
  const [me, setMe] = useState(null)
  const [nameDraft, setNameDraft] = useState(() => getDisplayName() || '')
  const [error, setError] = useState('')
  const [pending, setPending] = useState(false)
  const [loading, setLoading] = useState(!location.state?.room)
  const [toasts, setToasts] = useState([])
  const [chatMessages, setChatMessages] = useState([])
  const [game, setGame] = useState(null)
  const [hand, setHand] = useState([])
  const revisionRef = useRef(room?.revision ?? 0)
  const toastIdRef = useRef(0)
  const meRef = useRef(null)

  const applyGame = useCallback((payload) => {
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
    setChatMessages([])
    setGame(null)
    setHand([])
  }, [roomCode])

  function pushToast(text) {
    const id = ++toastIdRef.current
    setToasts((prev) => [...prev.slice(-4), { id, text }])
    setTimeout(() => {
      setToasts((prev) => prev.filter((item) => item.id !== id))
    }, 4000)
  }

  const appendChatMessage = useCallback((message) => {
    if (!message?.id) {
      return
    }
    setChatMessages((prev) => {
      if (prev.some((item) => item.id === message.id)) {
        return prev
      }
      const next = [...prev, message]
      return next.length > 50 ? next.slice(-50) : next
    })
  }, [])

  const applyRoom = useCallback((next, { keepAdmin = true } = {}) => {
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
    (event) => {
      if (!event || (event.roomCode && event.roomCode.toUpperCase() !== roomCode)) {
        return
      }
      if (typeof event.revision === 'number' && event.revision < revisionRef.current) {
        return
      }
      if (event.revision != null) {
        revisionRef.current = Math.max(revisionRef.current, event.revision)
      }

      const mergeEventRoom = (eventRoom) => {
        if (eventRoom) {
          applyRoom(eventRoom, { keepAdmin: true })
        }
      }

      switch (event.type) {
        case 'CHAT_MESSAGE_ADDED':
          appendChatMessage({
            id: event.messageId,
            roomCode: event.roomCode,
            kind: event.kind || 'user',
            actorType: event.actorType,
            actorId: event.actorId,
            displayName: event.displayName,
            text: event.text,
            createdAt: event.createdAt,
          })
          break
        case 'CHAT_SYSTEM_MESSAGE':
          appendChatMessage({
            id: event.messageId,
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
          // Notices arrive as CHAT_SYSTEM_MESSAGE from the server.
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
    [appendChatMessage, applyRoom, navigate, refreshGame, roomCode],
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
    if (!ready || location.state?.room) {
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
  }, [applyRoom, roomCode, location.state?.room, ready])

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

  async function run(action) {
    setError('')
    setPending(true)
    try {
      const result = await action()
      if (result) {
        applyRoom(result)
      }
    } catch (err) {
      setError(err.message || 'Action failed')
    } finally {
      setPending(false)
    }
  }

  async function onJoin(event, asSpectator = false) {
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
      setError(err.message || 'Could not leave room')
      setPending(false)
    }
  }

  async function onRemoveMember(member) {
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
      setError(err.message || 'Could not delete room')
      setPending(false)
    }
  }

  async function onStartGame(cardsPerPlayer) {
    setError('')
    setPending(true)
    try {
      applyGame(await gameApi.startGame(roomCode, cardsPerPlayer))
      applyRoom(await roomsApi.getRoom(roomCode))
    } catch (err) {
      setError(err.message || 'Could not start game')
    } finally {
      setPending(false)
    }
  }

  async function onPlayCards(cards, declaredRank) {
    setError('')
    setPending(true)
    try {
      applyGame(await gameApi.playCards(roomCode, cards, declaredRank))
    } catch (err) {
      setError(err.message || 'Could not play cards')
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
      setError(err.message || 'Could not pass')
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
      setError(err.message || 'Could not challenge')
    } finally {
      setPending(false)
    }
  }

  const leaveToJoinAfterReconnectFailure = useCallback(() => {
    roomsApi.leaveRoom(roomCode).catch(() => {})
    setRoom(null)
    setGame(null)
    setHand([])
    setChatMessages([])
    setError('Connection unstable — rejoin the room when ready.')
    // Stay on /rooms/:code so the join gate shows (not lobby home).
    navigate(`/rooms/${roomCode}`, { replace: true })
  }, [navigate, roomCode])

  if (!ready || loading) {
    return (
      <main className="screen">
        <p className="status">Loading room…</p>
      </main>
    )
  }

  if (!room) {
    const joinDisabled = pending || (isGuest && !nameDraft.trim()) || (!isGuest && !user)
    return (
      <main className="screen">
        <form className="card" onSubmit={(event) => onJoin(event, false)}>
          <p className="eyebrow">Room</p>
          <h1>{roomCode}</h1>

          {isGuest ? (
            <label>
              Name
              <input
                type="text"
                name="displayName"
                autoComplete="nickname"
                value={nameDraft}
                onChange={(event) => setNameDraft(event.target.value)}
                required
                autoFocus
              />
            </label>
          ) : (
            <p className="lede">Playing as {user?.name}</p>
          )}

          {error ? <p className="error">{error}</p> : null}

          <div className="actions">
            <button type="submit" disabled={joinDisabled}>
              {pending ? 'Joining…' : 'Join as player'}
            </button>
            <button
              type="button"
              className="button-secondary"
              disabled={joinDisabled}
              onClick={(event) => onJoin(event, true)}
            >
              Join as spectator
            </button>
          </div>

          <p className="switch">
            <Link to="/">Back to lobby</Link>
          </p>
        </form>
      </main>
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
        chatMessages={chatMessages}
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

function RoomSession({
  room,
  me,
  game,
  hand,
  error,
  pending,
  toasts,
  chatMessages,
  onLock,
  onUnlock,
  onLeave,
  onRemoveMember,
  onDelete,
  onStartGame,
  onPlayCards,
  onPassTurn,
  onChallenge,
}) {
  const { status: socketStatus, fatal: socketFatal, sendChatMessage } = useRoomRealtime()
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
  const [chatError, setChatError] = useState('')
  const [sending, setSending] = useState(false)
  const [cardsPerPlayer, setCardsPerPlayer] = useState(MIN_CARDS_PER_PLAYER)
  const chatLogRef = useRef(null)

  useEffect(() => {
    setCardsPerPlayer((prev) => Math.min(Math.max(prev, MIN_CARDS_PER_PLAYER), cardsMax))
  }, [cardsMax])

  useEffect(() => {
    const el = chatLogRef.current
    if (el) {
      el.scrollTop = el.scrollHeight
    }
  }, [chatMessages])

  function submitChatMessage(event) {
    event.preventDefault()
    const text = draft.trim()
    if (!text || sending) {
      return
    }
    setChatError('')
    setSending(true)
    try {
      // STOMP SEND; message appears via CHAT_MESSAGE_ADDED fan-out (incl. self).
      sendChatMessage(text)
      setDraft('')
    } catch (err) {
      setChatError(err.message || 'Could not send')
    } finally {
      setSending(false)
    }
  }

  return (
    <main className="screen screen--room">
      <div className="room-layout">
        <section className="card card--wide">
          <div className="toolbar">
            <div>
              <p className="eyebrow">Room</p>
              <h1>{room.code}</h1>
              <p className="lede">
                {room.locked ? 'locked' : 'open'}
                {isAdmin ? ' · you are admin' : ''}
                {isSpectator ? ' · spectating' : ''}
                {' · '}
                {socketStatus}
              </p>
            </div>
            <Link to="/">Lobby</Link>
          </div>

          {socketFatal ? (
            <p className="error">
              {socketFatal}. Go to Lobby and join again if you were timed out.
            </p>
          ) : null}
          {error ? <p className="error">{error}</p> : null}

          <div className="stack">
            <h2 className="section-title">Players</h2>
            <ul className="member-list">
              {members.map((member) => {
                const key = actorKey(member.actorType, member.actorId)
                const isSelf = myKey != null && key === myKey
                return (
                  <li key={key} className="member-row">
                    <span>
                      {memberLabel(member)}
                      {isSelf ? <span className="muted"> · you</span> : null}
                      <span className="muted"> · {member.role}</span>
                    </span>
                    <span className="member-row__meta">
                      <span
                        className={member.online ? 'badge badge--online' : 'badge badge--offline'}
                      >
                        {member.online ? 'online' : 'offline'}
                      </span>
                      {isAdmin && !isSelf ? (
                        <button
                          type="button"
                          className="button-danger button-compact"
                          disabled={pending}
                          onClick={() => onRemoveMember(member)}
                        >
                          Remove
                        </button>
                      ) : null}
                    </span>
                  </li>
                )
              })}
            </ul>
          </div>

          <div className="stack">
            <h2 className="section-title">Game</h2>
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
                <p className="muted">
                  Needs {MIN_PLAYERS}–4 seated players, all online. Deal {MIN_CARDS_PER_PLAYER}–
                  {playerCount >= MIN_PLAYERS ? cardsMax : '…'} cards each from one deck.
                </p>
                {isAdmin ? (
                  <div className="game-start">
                    <label className="game-start__field">
                      Cards per player
                      <select
                        value={cardsPerPlayer}
                        disabled={pending || playerCount < MIN_PLAYERS}
                        onChange={(event) => setCardsPerPlayer(Number(event.target.value))}
                      >
                        {Array.from(
                          { length: Math.max(0, cardsMax - MIN_CARDS_PER_PLAYER + 1) },
                          (_, index) => MIN_CARDS_PER_PLAYER + index,
                        ).map((value) => (
                          <option key={value} value={value}>
                            {value}
                          </option>
                        ))}
                      </select>
                    </label>
                    <button
                      type="button"
                      disabled={pending || !canStart}
                      onClick={() => onStartGame(cardsPerPlayer)}
                    >
                      {pending ? 'Starting…' : gameOver ? 'Restart game' : 'Start game'}
                    </button>
                    {!canStart ? (
                      <p className="muted">
                        {playerCount < MIN_PLAYERS
                          ? `Waiting for players (${playerCount}/${MIN_PLAYERS})`
                          : !allPlayersOnline
                            ? 'All players must be online'
                            : 'Cannot start yet'}
                      </p>
                    ) : null}
                  </div>
                ) : (
                  <p className="muted">
                    {gameOver ? 'Game over — waiting for admin to restart.' : 'Waiting for admin to start the game.'}
                  </p>
                )}
              </>
            )}
          </div>

          <div className="actions">
            {isAdmin ? (
              room.locked ? (
                <button type="button" disabled={pending} onClick={onUnlock}>
                  Unlock
                </button>
              ) : (
                <button type="button" disabled={pending} onClick={onLock}>
                  Lock
                </button>
              )
            ) : null}
            <button type="button" className="button-secondary" disabled={pending} onClick={onLeave}>
              Leave room
            </button>
          </div>
          {isAdmin && game ? (
            <p className="muted">
              {room.locked
                ? 'Locked — no one can join (including spectators).'
                : 'Unlocked — newcomers can spectate only while the game runs.'}
            </p>
          ) : null}

          <div className="stack">
            <h2 className="section-title">Danger zone</h2>
            <button type="button" className="button-danger" disabled={pending} onClick={onDelete}>
              Delete room (super admin)
            </button>
          </div>
        </section>

        <aside className="chat-panel" aria-label="Room chat">
          <div className="chat-panel__header">
            <h2 className="section-title">Chat</h2>
            <p className="chat-panel__hint">Live only — last 50, includes room notices</p>
          </div>

          <ul className="chat-log" ref={chatLogRef}>
            {chatMessages.length === 0 ? (
              <li>
                <p className="chat-log__empty">No messages yet.</p>
              </li>
            ) : (
              chatMessages.map((message) => (
                <li
                  key={message.id}
                  className={
                    message.kind === 'system' ? 'chat-message chat-message--system' : 'chat-message'
                  }
                >
                  {message.kind === 'system' ? (
                    <p className="chat-message__system">
                      <span>{message.text}</span>
                      <time dateTime={message.createdAt}>
                        {formatChatTime(message.createdAt)}
                      </time>
                    </p>
                  ) : (
                    <>
                      <div className="chat-message__meta">
                        <span className="chat-message__author">
                          {message.displayName || `${message.actorType}:${message.actorId}`}
                        </span>
                        <time dateTime={message.createdAt}>
                          {formatChatTime(message.createdAt)}
                        </time>
                      </div>
                      <p className="chat-message__text">{message.text}</p>
                    </>
                  )}
                </li>
              ))
            )}
          </ul>

          {chatError ? <p className="error">{chatError}</p> : null}

          <form className="chat-form" onSubmit={submitChatMessage}>
            <input
              type="text"
              name="chat"
              maxLength={500}
              placeholder="Say something…"
              value={draft}
              onChange={(event) => setDraft(event.target.value)}
              disabled={sending}
              autoComplete="off"
            />
            <button type="submit" disabled={sending || !draft.trim()}>
              {sending ? '…' : 'Send'}
            </button>
          </form>
        </aside>
      </div>

      <div className="toast-stack" aria-live="polite">
        {toasts.map((toast) => (
          <p key={toast.id} className="toast">
            {toast.text}
          </p>
        ))}
      </div>
    </main>
  )
}

function useActionCountdown(actionDeadlineAt) {
  const [remainingSeconds, setRemainingSeconds] = useState(null)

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

function winnerKeys(game) {
  return Array.isArray(game?.winners)
    ? game.winners.map((actor) => actorKey(actor.actorType, actor.actorId))
    : []
}

function WinnersSummary({ game }) {
  const winners = winnerKeys(game)
  const players = Array.isArray(game.players) ? game.players : []
  const labels = winners.map((key) => {
    const player = players.find((p) => actorKey(p.actorType, p.actorId) === key)
    return player?.displayName || key
  })
  return (
    <div className="stack">
      <p className="lede">Game over</p>
      {labels.length === 0 ? (
        <p className="muted">No winners recorded.</p>
      ) : (
        <ol className="member-list">
          {labels.map((label, index) => (
            <li key={`${label}-${index}`} className="member-row">
              <span>
                #{index + 1} {label}
              </span>
            </li>
          ))}
        </ol>
      )}
    </div>
  )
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
}) {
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
  const [selected, setSelected] = useState([])
  const [declaredRank, setDeclaredRank] = useState(game.declaredRank || 'ACE')
  const remainingSeconds = useActionCountdown(game.actionDeadlineAt)

  useEffect(() => {
    setSelected([])
    if (game.declaredRank) {
      setDeclaredRank(game.declaredRank)
    }
  }, [game.revision, game.declaredRank, hand])

  function cardKey(card, index) {
    return `${card.rank}-${card.suit}-${index}`
  }

  function toggleCard(index) {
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

  function submitPlay(event) {
    event.preventDefault()
    if (selected.length === 0 || pending) {
      return
    }
    const cards = selected.map((index) => hand[index]).filter(Boolean)
    // Always send — server blocks wrong turn / non-lead open ("Not your turn", etc.)
    onPlayCards?.(cards, isNewRound ? declaredRank : undefined)
  }

  return (
    <div className="game-panel">
      <p className="lede">
        {game.status}
        {game.roundStatus ? ` · ${game.roundStatus}` : ''}
        {game.declaredRank ? ` · claim ${formatRank(game.declaredRank)}` : ''}
        {' · '}
        pile {game.pileCardCount ?? 0}
        {game.lastPlayCardCount ? ` · last +${game.lastPlayCardCount}` : ''}
        {game.outOfPlayCount > 0 ? ` · ${game.outOfPlayCount} out of play` : ''}
      </p>
      {remainingSeconds != null ? (
        <p className={remainingSeconds <= 5 ? 'lede' : 'muted'} aria-live="polite">
          {isNewRound ? 'Lead must open' : 'Action'} in {remainingSeconds}s
          {game.turnTimeoutSeconds ? ` / ${game.turnTimeoutSeconds}s` : ''}
        </p>
      ) : null}
      {isSpectator ? (
        <p className="muted">Spectating — public table only (no hand, no plays).</p>
      ) : (
        <p className={isMyTurn ? 'lede' : 'muted'}>
          {isMyTurn
            ? isNewRound
              ? 'Your turn — open with 1–4 cards and a declared rank.'
              : 'Your turn — play 1–4 cards or pass.'
            : showChallenge
              ? isLastPlayActor
                ? 'Others may challenge your last play.'
                : 'You can challenge the last play.'
              : 'Not your turn.'}
        </p>
      )}
      {outKeys.size > 0 ? (
        <p className="muted">
          Winners so far:{' '}
          {winnerKeys(game)
            .map((key) => {
              const player = players.find((p) => actorKey(p.actorType, p.actorId) === key)
              return player?.displayName || key
            })
            .join(', ')}
        </p>
      ) : null}
      <ul className="member-list">
        {players.map((player) => {
          const key = actorKey(player.actorType, player.actorId)
          return (
            <li key={key} className="member-row">
              <span>
                {player.displayName || key}
                {myKey === key ? <span className="muted"> · you</span> : null}
                {leadKey === key ? <span className="muted"> · lead</span> : null}
                {currentKey === key ? <span className="muted"> · turn</span> : null}
                {pendingEmptyKey === key ? <span className="muted"> · pending out</span> : null}
              </span>
              <span className="member-row__meta">
                <span className="badge">{player.status}</span>
                <span className="muted">{player.cardCount} cards</span>
              </span>
            </li>
          )
        })}
      </ul>
      {isSpectator ? null : (
        <>
          <div className="hand">
            <h3 className="hand__title">Your hand</h3>
            {hand.length === 0 ? (
              <p className="muted">No cards left.</p>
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
          <form className="game-start" onSubmit={submitPlay}>
            {isNewRound ? (
              <label className="game-start__field">
                Declared rank
                <select
                  value={declaredRank}
                  disabled={pending}
                  onChange={(event) => setDeclaredRank(event.target.value)}
                >
                  {RANKS.map((rank) => (
                    <option key={rank} value={rank}>
                      {formatRank(rank)}
                    </option>
                  ))}
                </select>
              </label>
            ) : (
              <p className="muted">Claiming {formatRank(game.declaredRank)}</p>
            )}
            <div className="actions">
              <button type="submit" disabled={pending || selected.length === 0 || hand.length === 0}>
                {pending ? 'Playing…' : `Play ${selected.length || ''} card(s)`}
              </button>
              {canPass ? (
                <button
                  type="button"
                  className="button-secondary"
                  disabled={pending}
                  onClick={() => onPassTurn?.()}
                >
                  {pending ? '…' : 'Pass'}
                </button>
              ) : null}
              {showChallenge ? (
                <button
                  type="button"
                  className="button-danger"
                  disabled={pending || !canChallenge}
                  title={isLastPlayActor ? 'Cannot challenge your own play' : undefined}
                  onClick={() => onChallenge?.()}
                >
                  {pending ? '…' : 'Challenge'}
                </button>
              ) : null}
            </div>
          </form>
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

function formatRank(rank) {
  const map = {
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
  return map[rank] || rank
}

function formatSuit(suit) {
  const map = {
    SPADES: '♠',
    HEARTS: '♥',
    DIAMONDS: '♦',
    CLUBS: '♣',
  }
  return map[suit] || suit
}

function formatChatTime(value) {
  if (!value) {
    return ''
  }
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) {
    return ''
  }
  return date.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
}
