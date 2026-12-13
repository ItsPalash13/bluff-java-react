import { useEffect, useState, type FormEvent } from 'react'
import { Link as RouterLink, useNavigate } from 'react-router-dom'
import {
  Alert,
  Box,
  Button,
  Link,
  Paper,
  Stack,
  TextField,
  Typography,
} from '@mui/material'
import * as actorApi from '../api/actor'
import { joinRoomErrorMessage } from '../api/roomErrors'
import * as roomsApi from '../api/rooms'
import { useAuth } from '../auth/useAuth'
import { allowsAnonymous, requiresLogin } from '../config'
import { getDisplayName, setDisplayName } from '../guest/displayName'
import type { Room } from '../types'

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

function errorMessage(err: unknown, fallback: string) {
  return err instanceof Error ? err.message || fallback : fallback
}

export default function HomePage() {
  const { user, logout, ready } = useAuth()
  const navigate = useNavigate()
  const [nameDraft, setNameDraft] = useState(() => getDisplayName() || '')
  const [rooms, setRooms] = useState<Room[]>([])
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
      setError(errorMessage(err, 'Could not load rooms'))
    } finally {
      setLoadingRooms(false)
    }
  }

  useEffect(() => {
    if (isGuest || !ready) {
      return
    }
    void refreshRooms()
  }, [isGuest, ready])

  async function onLogout() {
    setError('')
    setPending(true)
    try {
      await logout()
      navigate(requiresLogin ? '/login' : '/', { replace: true })
    } catch (err) {
      setError(errorMessage(err, 'Could not log out'))
      setPending(false)
    }
  }

  async function onGuestCreateRoom(event: FormEvent) {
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
      navigate(`/${room.code}`, { state: { room } })
    } catch (err) {
      setError(errorMessage(err, 'Could not create room'))
      setPending(false)
    }
  }

  async function onCreate() {
    setError('')
    setPending(true)
    try {
      const room = await roomsApi.createRoom(user?.name)
      navigate(`/${room.code}`, { state: { room } })
    } catch (err) {
      setError(errorMessage(err, 'Could not create room'))
      setPending(false)
    }
  }

  async function onJoin(event: FormEvent, asSpectator = false) {
    event.preventDefault()
    setError('')
    setPending(true)
    try {
      const code = joinCode.trim().toLowerCase()
      const displayName = user?.name || getDisplayName()
      const room = asSpectator
        ? await roomsApi.spectateRoom(code, displayName)
        : await roomsApi.joinRoom(code, displayName)
      setJoinCode('')
      navigate(`/${room.code}`, { state: { room } })
    } catch (err) {
      setError(joinRoomErrorMessage(err, { asSpectator }))
      setPending(false)
    }
  }

  if (!ready) {
    return (
      <Box component="main" sx={screenSx}>
        <Typography color="common.white">Checking session…</Typography>
      </Box>
    )
  }

  if (isGuest) {
    return (
      <Box component="main" sx={screenSx}>
        <Paper component="form" onSubmit={onGuestCreateRoom} sx={paperSx}>
          <Typography variant="overline">Bluff</Typography>
          <Typography variant="h1">Create a room</Typography>
          <Typography>Enter a name, then create a room to play.</Typography>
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
          {error ? <Alert severity="error">{error}</Alert> : null}
          <Button type="submit" variant="contained" disabled={pending || !nameDraft.trim()}>
            {pending ? 'Creating…' : 'Create room'}
          </Button>
        </Paper>
      </Box>
    )
  }

  if (!user) {
    return null
  }

  return (
    <Box component="main" sx={screenSx}>
      <Paper sx={widePaperSx}>
        <Stack direction="row" spacing={2} useFlexGap sx={{ justifyContent: 'space-between', alignItems: 'flex-start' }}>
          <Box>
            <Typography variant="overline">Bluff</Typography>
            <Typography variant="h1">Lobby</Typography>
            <Typography>
              Signed in as {user.name} ({user.email})
            </Typography>
          </Box>
          <Button variant="contained" color="secondary" onClick={onLogout} disabled={pending}>
            {pending ? 'Logging out…' : 'Log out'}
          </Button>
        </Stack>

        {error ? <Alert severity="error">{error}</Alert> : null}

        <Box sx={sectionSx}>
          <Typography variant="h6" component="h2" sx={{ m: 0, fontSize: '1.05rem' }}>
            Create room
          </Typography>
          <Button variant="contained" onClick={onCreate} disabled={pending}>
            {pending ? 'Creating…' : 'Create room'}
          </Button>
        </Box>

        <Box component="form" onSubmit={(event) => onJoin(event, false)} sx={sectionSx}>
          <Typography variant="h6" component="h2" sx={{ m: 0, fontSize: '1.05rem' }}>
            Join room
          </Typography>
          <TextField
            label="Room code"
            value={joinCode}
            onChange={(event) => setJoinCode(event.target.value.toLowerCase())}
            placeholder="e.g. ab12cd"
            autoComplete="off"
            spellCheck={false}
            required
          />
          <Stack direction="row" spacing={1.25} useFlexGap sx={{ flexWrap: 'wrap' }}>
            <Button type="submit" variant="contained" disabled={pending || !joinCode.trim()}>
              Join as player
            </Button>
            <Button
              type="button"
              variant="contained"
              color="secondary"
              disabled={pending || !joinCode.trim()}
              onClick={(event) => onJoin(event, true)}
            >
              Join as spectator
            </Button>
          </Stack>
        </Box>

        <Box sx={sectionSx}>
          <Stack direction="row" spacing={2} useFlexGap sx={{ justifyContent: 'space-between', alignItems: 'center' }}>
            <Typography variant="h6" component="h2" sx={{ m: 0, fontSize: '1.05rem' }}>
              Your rooms
            </Typography>
            <Button
              variant="contained"
              color="secondary"
              onClick={refreshRooms}
              disabled={loadingRooms}
            >
              Refresh
            </Button>
          </Stack>
          {loadingRooms ? <Typography color="text.secondary">Loading rooms…</Typography> : null}
          {!loadingRooms && rooms.length === 0 ? (
            <Typography color="text.secondary">No rooms yet. Create one above.</Typography>
          ) : null}
          <Stack spacing={1.25} useFlexGap>
            {rooms.map((room) => (
              <Paper
                key={room.code}
                variant="outlined"
                sx={{
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'space-between',
                  gap: 1.5,
                  p: 1.5,
                  bgcolor: '#fffdf8',
                }}
              >
                <Box>
                  <Typography sx={{ fontWeight: 700 }}>
                    {room.code}
                  </Typography>
                  <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>
                    {room.locked ? 'locked' : 'open'}
                    {room.admin ? ' · admin' : ''}
                  </Typography>
                </Box>
                <Link component={RouterLink} to={`/${room.code}`} state={{ room }}>
                  Open
                </Link>
              </Paper>
            ))}
          </Stack>
        </Box>
      </Paper>
    </Box>
  )
}
