import Box from '@mui/material/Box'
import type { ReactNode } from 'react'
import { Navigate, Route, Routes, useParams } from 'react-router-dom'
import { useAuth } from './auth/useAuth'
import { isHtmlBootPending, isHtmlBootVisible } from './boot/bootLoader'
import BootWaitingScreen from './boot/BootWaitingScreen'
import { useServerHealth } from './boot/ServerHealthProvider'
import { allowsRegisteredAuth, requiresLogin } from './config'
import LoginPage from './pages/auth/LoginPage'
import SignupPage from './pages/auth/SignupPage'
import HomePage from './pages/home/HomePage'
import RoomPage from './pages/room/RoomPage'
import { themeSurfaceSx, useGameTheme } from './themes'

function RequireAuth({ children }: { children: ReactNode }) {
  const { user, ready } = useAuth()
  const server = useServerHealth()
  const { theme } = useGameTheme()
  if (!ready || !server.ready) {
    if (isHtmlBootPending() || isHtmlBootVisible()) {
      return (
        <Box
          component="main"
          sx={{
            ...themeSurfaceSx(theme, 'home'),
            display: 'grid',
            placeItems: 'center',
            p: 3,
          }}
        />
      )
    }
    return <BootWaitingScreen progress={server.progress} label={server.label} />
  }
  if (!user) {
    return <Navigate to="/login" replace />
  }
  return children
}

function Guarded({ children }: { children: ReactNode }) {
  if (requiresLogin) {
    return <RequireAuth>{children}</RequireAuth>
  }
  return children
}

const ROOM_CODE_RE = /^[a-z0-9]{6}$/

function RoomsPathRedirect() {
  const { roomCode } = useParams()
  const code = (roomCode || '').trim().toLowerCase()
  if (!ROOM_CODE_RE.test(code)) {
    return <Navigate to="/" replace />
  }
  return <Navigate to={`/${code}`} replace />
}

function RoomRoute() {
  const { roomCode } = useParams()
  const code = (roomCode || '').trim().toLowerCase()
  if (!ROOM_CODE_RE.test(code)) {
    return <Navigate to="/" replace />
  }
  return (
    <Guarded>
      <RoomPage />
    </Guarded>
  )
}

export default function App() {
  return (
    <Routes>
      <Route
        path="/"
        element={
          <Guarded>
            <HomePage />
          </Guarded>
        }
      />
      {allowsRegisteredAuth ? (
        <>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/signup" element={<SignupPage />} />
        </>
      ) : (
        <>
          <Route path="/login" element={<Navigate to="/" replace />} />
          <Route path="/signup" element={<Navigate to="/" replace />} />
        </>
      )}
      <Route path="/rooms/:roomCode" element={<RoomsPathRedirect />} />
      <Route path="/:roomCode" element={<RoomRoute />} />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}
