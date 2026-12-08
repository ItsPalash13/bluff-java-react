import { useCallback, useEffect, useRef, useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom'
import * as actorApi from '../api/actor'
import * as roomsApi from '../api/rooms'
import { useAuth } from '../auth/useAuth'
import { allowsAnonymous } from '../config'
import { getDisplayName, setDisplayName } from '../guest/displayName'
import RoomRealtimeProvider from '../ws/RoomRealtimeProvider'
import { useRoomRealtime } from '../ws/roomRealtimeContext'
import { memberLabel } from '../ws/roomSocket'

function actorKey(type, id) {
  return `${type}:${id}`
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
  const revisionRef = useRef(room?.revision ?? 0)
  const toastIdRef = useRef(0)
  const meRef = useRef(null)

  const isGuest = allowsAnonymous && !user

  useEffect(() => {
    meRef.current = me
  }, [me])

  useEffect(() => {
    setChatMessages([])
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
            actorType: event.actorType,
            actorId: event.actorId,
            displayName: event.displayName,
            text: event.text,
            createdAt: event.createdAt,
          })
          break
        case 'ROOM_SNAPSHOT':
        case 'ROOM_UPDATED':
          mergeEventRoom(event.room)
          break
        case 'MEMBER_JOINED':
          pushToast(`${memberLabel(event.member)} joined`)
          mergeEventRoom(event.room)
          break
        case 'MEMBER_DISCONNECTED':
          pushToast(`${memberLabel(event.member)} disconnected`)
          mergeEventRoom(event.room)
          break
        case 'MEMBER_RECONNECTED':
          pushToast(`${memberLabel(event.member)} reconnected`)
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
            navigate('/', { replace: true })
            break
          }
          pushToast(`${memberLabel(event.member)} left`)
          mergeEventRoom(event.room)
          break
        }
        case 'ADMIN_CHANGED':
          pushToast(`${memberLabel(event.admin)} is now admin`)
          mergeEventRoom(event.room)
          break
        case 'ROOM_CLOSED':
          pushToast('Room closed')
          setRoom(null)
          navigate('/', { replace: true })
          break
        default:
          mergeEventRoom(event.room)
      }
    },
    [appendChatMessage, applyRoom, navigate, roomCode],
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

  async function onJoin(event) {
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
      const joined = await roomsApi.joinRoom(roomCode, displayName)
      applyRoom(joined)
    } catch (err) {
      setError(err.message || 'Could not join room')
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

  if (!ready || loading) {
    return (
      <main className="screen">
        <p className="status">Loading room…</p>
      </main>
    )
  }

  if (!room) {
    return (
      <main className="screen">
        <form className="card" onSubmit={onJoin}>
          <p className="eyebrow">Room</p>
          <h1>{roomCode}</h1>
          <p className="lede">Join this room to play.</p>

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

          <button
            type="submit"
            disabled={pending || (isGuest && !nameDraft.trim()) || (!isGuest && !user)}
          >
            {pending ? 'Joining…' : 'Join room'}
          </button>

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
    >
      <RoomSession
        room={room}
        me={me}
        error={error}
        pending={pending}
        toasts={toasts}
        chatMessages={chatMessages}
        onLock={() => run(() => roomsApi.lockRoom(roomCode))}
        onUnlock={() => run(() => roomsApi.unlockRoom(roomCode))}
        onLeave={onLeave}
        onRemoveMember={onRemoveMember}
        onDelete={onDelete}
      />
    </RoomRealtimeProvider>
  )
}

function RoomSession({
  room,
  me,
  error,
  pending,
  toasts,
  chatMessages,
  onLock,
  onUnlock,
  onLeave,
  onRemoveMember,
  onDelete,
}) {
  const { status: socketStatus, fatal: socketFatal, sendChatMessage } = useRoomRealtime()
  const isAdmin = Boolean(room.admin)
  const members = Array.isArray(room.members) ? room.members : []
  const myKey = me ? actorKey(me.type, me.id) : null
  const [draft, setDraft] = useState('')
  const [chatError, setChatError] = useState('')
  const [sending, setSending] = useState(false)
  const chatLogRef = useRef(null)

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

          <div className="actions">
            {room.locked ? (
              <button type="button" disabled={pending} onClick={onUnlock}>
                Unlock
              </button>
            ) : (
              <button type="button" disabled={pending} onClick={onLock}>
                Lock
              </button>
            )}
            <button type="button" className="button-secondary" disabled={pending} onClick={onLeave}>
              Leave room
            </button>
          </div>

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
            <p className="chat-panel__hint">Live only — last 50, cleared on refresh</p>
          </div>

          <ul className="chat-log" ref={chatLogRef}>
            {chatMessages.length === 0 ? (
              <li>
                <p className="chat-log__empty">No messages yet.</p>
              </li>
            ) : (
              chatMessages.map((message) => (
                <li key={message.id} className="chat-message">
                  <div className="chat-message__meta">
                    <span className="chat-message__author">
                      {message.displayName || `${message.actorType}:${message.actorId}`}
                    </span>
                    <time dateTime={message.createdAt}>
                      {formatChatTime(message.createdAt)}
                    </time>
                  </div>
                  <p className="chat-message__text">{message.text}</p>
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
