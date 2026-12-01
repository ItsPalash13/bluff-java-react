import { useEffect, useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom'
import * as roomsApi from '../api/rooms'

export default function RoomPage() {
  const { roomCode: roomCodeParam } = useParams()
  const roomCode = (roomCodeParam || '').toUpperCase()
  const location = useLocation()
  const navigate = useNavigate()
  const [room, setRoom] = useState(location.state?.room ?? null)
  const [removeUserId, setRemoveUserId] = useState('')
  const [error, setError] = useState('')
  const [pending, setPending] = useState(false)
  const [loading, setLoading] = useState(!location.state?.room)

  useEffect(() => {
    let active = true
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
        } else if (!location.state?.room) {
          setError('Room not found in your memberships')
        }
      })
      .catch((err) => {
        if (active) setError(err.message || 'Could not load room')
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [roomCode, location.state?.room])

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
      await roomsApi.removePlayer(roomCode, Number(removeUserId))
      setRemoveUserId('')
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

  if (loading) {
    return (
      <main className="screen">
        <p className="status">Loading room…</p>
      </main>
    )
  }

  if (!room) {
    return (
      <main className="screen">
        <section className="card">
          <p className="error">{error || 'Room unavailable'}</p>
          <Link to="/">Back to lobby</Link>
        </section>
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
              User id
              <input
                value={removeUserId}
                onChange={(event) => setRemoveUserId(event.target.value)}
                inputMode="numeric"
                required
              />
            </label>
            <button type="submit" disabled={pending || !removeUserId}>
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
