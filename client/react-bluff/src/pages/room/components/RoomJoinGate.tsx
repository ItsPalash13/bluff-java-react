import type { FormEvent, ReactNode } from 'react'
import { Link as RouterLink } from 'react-router-dom'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Link from '@mui/material/Link'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import ButtonLoader from '../../../components/ButtonLoader'
import GuestIdentityForm from '../../../components/GuestIdentityForm'
import { themeLinkColor, themePanelSx, themeSurfaceSx, useGameTheme } from '../../../themes'

const screenLayoutSx = {
  display: 'grid',
  placeItems: 'center',
  p: 3,
}

type RoomJoinGateProps = {
  roomCode: string
  isGuest: boolean
  userName?: string | null
  nameDraft: string
  onNameChange: (name: string) => void
  avatarDraft: string
  onAvatarChange: (avatarImageId: string) => void
  error: string
  pending: boolean
  joinDisabled: boolean
  onJoin: (event: FormEvent, asSpectator?: boolean) => void
  /** Optional message above the form (e.g. loading already handled outside). */
  children?: ReactNode
}

export default function RoomJoinGate({
  roomCode,
  isGuest,
  userName,
  nameDraft,
  onNameChange,
  avatarDraft,
  onAvatarChange,
  error,
  pending,
  joinDisabled,
  onJoin,
}: RoomJoinGateProps) {
  const { theme } = useGameTheme()
  const screenSx = { ...themeSurfaceSx(theme, 'room'), ...screenLayoutSx }
  const paperSx = themePanelSx(theme)

  return (
    <Box component="main" sx={{ ...screenSx, position: 'relative' }}>
      <Link
        component={RouterLink}
        to="/"
        sx={{
          position: 'absolute',
          top: 16,
          left: 16,
          zIndex: 5,
          fontWeight: 800,
          color: themeLinkColor(theme),
          textShadow: '0 1px 2px rgb(0 0 0 / 55%)',
        }}
      >
        Lobby
      </Link>

      <Paper component="form" onSubmit={(event) => onJoin(event, false)} sx={paperSx}>
        <Typography variant="overline">Room</Typography>
        <Typography variant="h1">{roomCode}</Typography>

        {isGuest ? (
          <GuestIdentityForm
            name={nameDraft}
            onNameChange={onNameChange}
            avatarImageId={avatarDraft}
            onAvatarChange={onAvatarChange}
            nameAutoFocus
          />
        ) : (
          <>
            <Typography>Playing as {userName}</Typography>
            <GuestIdentityForm
              name={nameDraft}
              onNameChange={onNameChange}
              avatarImageId={avatarDraft}
              onAvatarChange={onAvatarChange}
              showName={false}
            />
          </>
        )}

        {error ? <Alert severity="error">{error}</Alert> : null}

        <Stack direction="row" spacing={1.25} useFlexGap sx={{ flexWrap: 'wrap' }}>
          <Button type="submit" variant="contained" disabled={joinDisabled} aria-busy={pending}>
            {pending ? <ButtonLoader /> : 'Join as player'}
          </Button>
          <Button
            type="button"
            variant="contained"
            color="secondary"
            disabled={joinDisabled}
            aria-busy={pending}
            onClick={(event) => onJoin(event, true)}
          >
            {pending ? <ButtonLoader /> : 'Join as spectator'}
          </Button>
        </Stack>
      </Paper>
    </Box>
  )
}
