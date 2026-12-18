import { useState, type FormEvent } from 'react'
import { Link as RouterLink, Navigate, useNavigate } from 'react-router-dom'
import {
  Alert,
  Box,
  Button,
  Link,
  Paper,
  TextField,
  Typography,
} from '@mui/material'
import { useAuth } from '../../auth/useAuth'
import ButtonLoader from '../../components/ButtonLoader'
import { themePanelSx, themeSurfaceSx, useGameTheme } from '../../themes'
import { errorMessage } from '../../lib/errorMessage'

export default function LoginPage() {
  const { user, ready, login } = useAuth()
  const { theme } = useGameTheme()
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [pending, setPending] = useState(false)

  if (ready && user) {
    return <Navigate to="/" replace />
  }

  async function onSubmit(event: FormEvent) {
    event.preventDefault()
    setError('')
    setPending(true)
    try {
      await login({ email, password })
      navigate('/', { replace: true })
    } catch (err) {
      setError(errorMessage(err, 'Could not sign in'))
    } finally {
      setPending(false)
    }
  }

  return (
    <Box
      component="main"
      sx={{
        ...themeSurfaceSx(theme, 'home'),
        display: 'grid',
        placeItems: 'center',
        p: 3,
      }}
    >
      <Paper component="form" onSubmit={onSubmit} sx={themePanelSx(theme)}>
        <Typography variant="overline">Bluff</Typography>
        <Typography variant="h1">Log in</Typography>
        <TextField
          label="Email"
          type="email"
          name="email"
          autoComplete="username"
          value={email}
          onChange={(event) => setEmail(event.target.value)}
          required
        />
        <TextField
          label="Password"
          type="password"
          name="password"
          autoComplete="current-password"
          value={password}
          onChange={(event) => setPassword(event.target.value)}
          required
        />
        {error ? <Alert severity="error">{error}</Alert> : null}
        <Button
          type="submit"
          variant="contained"
          disabled={pending || !ready}
          aria-busy={pending}
        >
          {pending ? <ButtonLoader /> : 'Log in'}
        </Button>
        <Typography variant="body2">
          New here?{' '}
          <Link component={RouterLink} to="/signup">
            Create an account
          </Link>
        </Typography>
      </Paper>
    </Box>
  )
}
