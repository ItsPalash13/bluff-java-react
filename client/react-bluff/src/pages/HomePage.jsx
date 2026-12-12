import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import * as actorApi from '../api/actor'
import { joinRoomErrorMessage } from '../api/roomErrors'
import * as roomsApi from '../api/rooms'
import { useAuth } from '../auth/useAuth'
import { allowsAnonymous, requiresLogin } from '../config'
import { getDisplayName, setDisplayName } from '../guest/displayName'

export default function HomePage() {
  const { user, logout, ready } = useAuth()
  const navigate = useNavigate()
  const [nameDraft, setNameDraft] = useState(() => getDisplayName() || '')
  const [rooms, setRooms] = useState([])
  const [joinCode, setJoinCode] = useState('')
  const [error, setError] = useState('')
  const [pending, setPending] = useState(false)
  const [loadingRooms, setLoadingRooms] = useState(true)

  const isGuest = allowsAnonymous && !user

  async function refreshRooms() {
    setLoadingRooms(true)
    try {
      const next = await roomsApi.listRooms()
      setRooms(Array.isArray(next) ? next : [])
      setError('')
    } catch (err) {
      setError(err.message || 'Could not load rooms')
    } finally {
      setLoadingRooms(false)
    }
  }

  useEffect(() => {
    if (isGuest || !ready) {
      return
    }
    refreshRooms()
  }, [isGuest, ready])

  async function onLogout() {
    setError('')
    setPending(true)
    try {
      await logout()
      navigate(requiresLogin ? '/login' : '/', { replace: true })
    } catch (err) {
      setError(err.message || 'Could not log out')
      setPending(false)
    }
  }

  async function onGuestCreateRoom(event) {
    event.preventDefault()
    if (!setDisplayName(nameDraft)) {
      setError('Name is required')
      return
    }
    setError('')
    setPending(true)
    try {
      await actorApi.getMe()
      const room = await roomsApi.createRoom(getDisplayName())
      navigate(`/rooms/${room.code}`, { state: { room } })
    } catch (err) {
      setError(err.message || 'Could not create room')
      setPending(false)
    }
  }

  async function onCreate() {
    setError('')
    setPending(true)
    try {
      const room = await roomsApi.createRoom(user?.name)
      navigate(`/rooms/${room.code}`, { state: { room } })
    } catch (err) {
      setError(err.message || 'Could not create room')
      setPending(false)
    }
  }

  async function onJoin(event, asSpectator = false) {
    event.preventDefault()
    setError('')
    setPending(true)
    try {
      const code = joinCode.trim().toUpperCase()
      const displayName = user?.name || getDisplayName()
      const room = asSpectator
        ? await roomsApi.spectateRoom(code, displayName)
        : await roomsApi.joinRoom(code, displayName)
      setJoinCode('')
      navigate(`/rooms/${room.code}`, { state: { room } })
    } catch (err) {
      setError(joinRoomErrorMessage(err, { asSpectator }))
      setPending(false)
    }
  }

  if (!ready) {
    return (
      <main className="screen">
        <p className="status">Checking session…</p>
      </main>
    )
  }

  if (isGuest) {
    return (
      <main className="screen">
        <form className="card" onSubmit={onGuestCreateRoom}>
          <p className="eyebrow">Bluff</p>
          <h1>Create a room</h1>
          <p className="lede">Enter a name, then create a room to play.</p>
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
          {error ? <p className="error">{error}</p> : null}
          <button type="submit" disabled={pending || !nameDraft.trim()}>
            {pending ? 'Creating…' : 'Create room'}
          </button>
        </form>
      </main>
    )
  }

  return (
    <main className="screen">
      <section className="card card--wide">
        <div className="toolbar">
          <div>
            <p className="eyebrow">Bluff</p>
            <h1>Lobby</h1>
            <p className="lede">
              Signed in as {user.name} ({user.email})
            </p>
          </div>
          <button type="button" className="button-secondary" onClick={onLogout} disabled={pending}>
            {pending ? 'Logging out…' : 'Log out'}
          </button>
        </div>

        {error ? <p className="error">{error}</p> : null}

        <div className="stack">
          <h2 className="section-title">Create room</h2>
          <button type="button" onClick={onCreate} disabled={pending}>
            {pending ? 'Creating…' : 'Create room'}
          </button>
        </div>

        <form className="stack" onSubmit={(event) => onJoin(event, false)}>
          <h2 className="section-title">Join room</h2>
          <label>
            Room code
            <input
              value={joinCode}
              onChange={(event) => setJoinCode(event.target.value.toUpperCase())}
              placeholder="e.g. AB12CD"
              autoComplete="off"
              spellCheck={false}
              required
            />
          </label>
          <div className="actions">
            <button type="submit" disabled={pending || !joinCode.trim()}>
              Join as player
            </button>
            <button
              type="button"
              className="button-secondary"
              disabled={pending || !joinCode.trim()}
              onClick={(event) => onJoin(event, true)}
            >
              Join as spectator
            </button>
          </div>
        </form>

        <div className="stack">
          <div className="toolbar">
            <h2 className="section-title">Your rooms</h2>
            <button type="button" className="button-secondary" onClick={refreshRooms} disabled={loadingRooms}>
              Refresh
            </button>
          </div>
          {loadingRooms ? <p className="status">Loading rooms…</p> : null}
          {!loadingRooms && rooms.length === 0 ? <p className="status">No rooms yet. Create one above.</p> : null}
          <ul className="room-list">
            {rooms.map((room) => (
              <li key={room.code} className="room-list__item">
                <div>
                  <strong>{room.code}</strong>
                  <p className="muted">
                    {room.locked ? 'locked' : 'open'}
                    {room.admin ? ' · admin' : ''}
                  </p>
                </div>
                <Link to={`/rooms/${room.code}`} state={{ room }}>
                  Open
                </Link>
              </li>
            ))}
          </ul>
        </div>
      </section>
    </main>
  )
}
