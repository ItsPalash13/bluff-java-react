import { useEffect, useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom'
import * as actorApi from '../api/actor'
import * as roomsApi from '../api/rooms'
import { useAuth } from '../auth/useAuth'
import { allowsAnonymous } from '../config'
import { getDisplayName, setDisplayName } from '../guest/displayName'

export default function RoomPage() {
  const { roomCode: roomCodeParam } = useParams()
  const roomCode = (roomCodeParam || '').toUpperCase()
  const location = useLocation()
  const navigate = useNavigate()
  const { user, ready } = useAuth()
  const [room, setRoom] = useState(location.state?.room ?? null)
  const [nameDraft, setNameDraft] = useState(() => getDisplayName() || '')
  const [removeActorType, setRemoveActorType] = useState('USER')
  const [removeActorId, setRemoveActorId] = useState('')
  const [error, setError] = useState('')
  const [pending, setPending] = useState(false)
  const [loading, setLoading] = useState(!location.state?.room)

  const isGuest = allowsAnonymous && !user

  useEffect(() => {
    if (!ready || location.state?.room) {
      setLoading(false)
      return
    }
    let active = true
    setLoading(true)
    roomsApi
      .listRooms()
      .then((rooms) => {
        if (!active) return
        const found = (rooms || []).find(
          (item) => (item.code || '').toUpperCase() === roomCode,
        )
        if (found) {
          setRoom(found)
          setError('')
        }
      })
      .catch(() => {
        // Not a member yet, or anonymous first visit — show join gate.
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [roomCode, location.state?.room, ready])

  async function run(action) {
    setError('')
    setPending(true)
    try {
      const result = await action()
      if (result) {
        setRoom(result)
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
      if (isGuest) {
        if (!setDisplayName(nameDraft)) {
          setError('Name is required')
          setPending(false)
          return
        }
        await actorApi.getMe()
      }
      const joined = await roomsApi.joinRoom(roomCode)
      setRoom(joined)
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

  async function onRemove(event) {
    event.preventDefault()
    await run(async () => {
      await roomsApi.removePlayer(roomCode, {
        actorType: removeActorType,
        actorId: removeActorId.trim(),
      })
      setRemoveActorId('')
      return room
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

  const isAdmin = Boolean(room.admin)

  return (
    <main className="screen">
      <section className="card card--wide">
        <div className="toolbar">
          <div>
            <p className="eyebrow">Room</p>
            <h1>{room.code}</h1>
            <p className="lede">
              {room.locked ? 'locked' : 'open'}
              {isAdmin ? ' · you are admin' : ''}
            </p>
          </div>
          <Link to="/">Lobby</Link>
        </div>

        {error ? <p className="error">{error}</p> : null}

        <div className="actions">
          {room.locked ? (
            <button type="button" disabled={pending} onClick={() => run(() => roomsApi.unlockRoom(roomCode))}>
              Unlock
            </button>
          ) : (
            <button type="button" disabled={pending} onClick={() => run(() => roomsApi.lockRoom(roomCode))}>
              Lock
            </button>
          )}
          <button type="button" className="button-secondary" disabled={pending} onClick={onLeave}>
            Leave room
          </button>
        </div>

        {isAdmin ? (
          <form className="stack" onSubmit={onRemove}>
            <h2 className="section-title">Remove player</h2>
            <label>
              Actor type
              <select
                value={removeActorType}
                onChange={(event) => setRemoveActorType(event.target.value)}
              >
                <option value="USER">USER</option>
                <option value="ANONYMOUS">ANONYMOUS</option>
              </select>
            </label>
            <label>
              Actor id
              <input
                value={removeActorId}
                onChange={(event) => setRemoveActorId(event.target.value)}
                required
              />
            </label>
            <button type="submit" disabled={pending || !removeActorId.trim()}>
              Remove
            </button>
          </form>
        ) : null}

        <div className="stack">
          <h2 className="section-title">Danger zone</h2>
          <button type="button" className="button-danger" disabled={pending} onClick={onDelete}>
            Delete room (super admin)
          </button>
        </div>
      </section>
    </main>
  )
}
