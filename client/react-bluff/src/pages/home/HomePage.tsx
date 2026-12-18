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
import * as actorApi from '../../api/actor'
import { joinRoomErrorMessage } from '../../api/roomErrors'
import * as roomsApi from '../../api/rooms'
import { useAuth } from '../../auth/useAuth'
import { isHtmlBootPending, isHtmlBootVisible } from '../../boot/bootLoader'
import BootWaitingScreen from '../../boot/BootWaitingScreen'
import { useServerHealth } from '../../boot/ServerHealthProvider'
import AvatarPicker from '../../components/AvatarPicker'
import ButtonLoader from '../../components/ButtonLoader'
import GuestIdentityForm from '../../components/GuestIdentityForm'
import { allowsAnonymous, requiresLogin } from '../../config'
import {
  themeInsetSx,
  themePanelSx,
  themeSectionSx,
  themeSurfaceSx,
  useGameTheme,
} from '../../themes'
import { getAvatarImageId, setAvatarImageId } from '../../guest/avatarPreference'
import { getDisplayName, resolveDisplayName } from '../../guest/displayName'
import { errorMessage } from '../../lib/errorMessage'
import { playClick } from '../../sounds/sfx'
import type { Room } from '../../types'

const screenLayoutSx = {
  display: 'grid',
  placeItems: 'center',
  p: 3,
}

export default function HomePage() {
  const { user, logout, ready } = useAuth()
  const server = useServerHealth()
  const { theme } = useGameTheme()
  const navigate = useNavigate()
  const [nameDraft, setNameDraft] = useState(() => getDisplayName() || '')
  const [avatarDraft, setAvatarDraft] = useState(() => getAvatarImageId())
  const [rooms, setRooms] = useState<Room[]>([])
  const [joinCode, setJoinCode] = useState('')
  const [error, setError] = useState('')
  const [pending, setPending] = useState(false)
  const [loadingRooms, setLoadingRooms] = useState(true)

  function pickAvatar(avatarImageId: string) {
    setAvatarDraft(setAvatarImageId(avatarImageId))
  }

  const isGuest = allowsAnonymous && !user
  const screenSx = { ...themeSurfaceSx(theme, 'home'), ...screenLayoutSx }
  const paperSx = themePanelSx(theme)
  const widePaperSx = themePanelSx(theme, { wide: true })
  const sectionSx = themeSectionSx(theme)
  const insetSx = themeInsetSx(theme)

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
    playClick()
    const displayName = resolveDisplayName(nameDraft)
    setNameDraft(displayName)
    setError('')
    setPending(true)
    try {
      await actorApi.getMe()
      const room = await roomsApi.createRoom(displayName, getAvatarImageId())
      navigate(`/${room.code}`, { state: { room } })
    } catch (err) {
      setError(errorMessage(err, 'Could not create room'))
      setPending(false)
    }
  }

  async function onCreate() {
    playClick()
    setError('')
    setPending(true)
    try {
      const room = await roomsApi.createRoom(user?.name, getAvatarImageId())
      navigate(`/${room.code}`, { state: { room } })
    } catch (err) {
      setError(errorMessage(err, 'Could not create room'))
      setPending(false)
    }
  }

  async function onJoin(event: FormEvent, asSpectator = false) {
    event.preventDefault()
    playClick()
    setError('')
    setPending(true)
    try {
      const code = joinCode.trim().toLowerCase()
      const displayName = user?.name || getDisplayName()
      const avatarImageId = getAvatarImageId()
      const room = asSpectator
        ? await roomsApi.spectateRoom(code, displayName, avatarImageId)
        : await roomsApi.joinRoom(code, displayName, avatarImageId)
      setJoinCode('')
      navigate(`/${room.code}`, { state: { room } })
    } catch (err) {
      setError(joinRoomErrorMessage(err, { asSpectator }))
      setPending(false)
    }
  }

  if (!ready || !server.ready) {
    // HTML splash owns first paint — don't flash a second card under it.
    if (isHtmlBootPending() || isHtmlBootVisible()) {
      return <Box component="main" sx={screenSx} />
    }
    return <BootWaitingScreen progress={server.progress} label={server.label} />
  }

  if (isGuest) {
    return (
      <Box component="main" sx={screenSx}>
        <Paper component="form" onSubmit={onGuestCreateRoom} sx={paperSx}>
          <Typography variant="overline">Bluff</Typography>
          <Typography variant="h1">Create a room</Typography>
          <Typography>Enter a name (or leave blank for a random one), then create a room.</Typography>
          <GuestIdentityForm
            name={nameDraft}
            onNameChange={setNameDraft}
            avatarImageId={avatarDraft}
            onAvatarChange={pickAvatar}
            nameAutoFocus
          />
          {error ? <Alert severity="error">{error}</Alert> : null}
          <Button type="submit" variant="contained" disabled={pending} aria-busy={pending}>
            {pending ? <ButtonLoader /> : 'Create room'}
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
          <Button
            variant="contained"
            color="secondary"
            onClick={onLogout}
            disabled={pending}
            aria-busy={pending}
          >
            {pending ? <ButtonLoader /> : 'Log out'}
          </Button>
        </Stack>

        {error ? <Alert severity="error">{error}</Alert> : null}

        <Box sx={sectionSx}>
          <Typography variant="h6" component="h2" sx={{ m: 0, fontSize: '1.05rem' }}>
            Your look
          </Typography>
          <AvatarPicker value={avatarDraft} onChange={pickAvatar} />
        </Box>

        <Box sx={sectionSx}>
          <Typography variant="h6" component="h2" sx={{ m: 0, fontSize: '1.05rem' }}>
            Create room
          </Typography>
          <Button variant="contained" onClick={onCreate} disabled={pending} aria-busy={pending}>
            {pending ? <ButtonLoader /> : 'Create room'}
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
            <Button
              type="submit"
              variant="contained"
              disabled={pending || !joinCode.trim()}
              aria-busy={pending}
            >
              {pending ? <ButtonLoader /> : 'Join as player'}
            </Button>
            <Button
              type="button"
              variant="contained"
              color="secondary"
              disabled={pending || !joinCode.trim()}
              aria-busy={pending}
              onClick={(event) => onJoin(event, true)}
            >
              {pending ? <ButtonLoader /> : 'Join as spectator'}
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
              aria-busy={loadingRooms}
            >
              {loadingRooms ? <ButtonLoader size={16} /> : 'Refresh'}
            </Button>
          </Stack>
          {loadingRooms ? (
            <Stack direction="row" spacing={1} useFlexGap sx={{ alignItems: 'center' }}>
              <ButtonLoader size={16} />
              <Typography color="text.secondary">Loading rooms</Typography>
            </Stack>
          ) : null}
          {!loadingRooms && rooms.length === 0 ? (
            <Typography color="text.secondary">No rooms yet. Create one above.</Typography>
          ) : null}
          <Stack spacing={1.25} useFlexGap>
            {rooms.map((room) => (
              <Paper key={room.code} variant="outlined" sx={insetSx}>
                <Box>
                  <Typography sx={{ fontWeight: 700 }}>{room.code}</Typography>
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
