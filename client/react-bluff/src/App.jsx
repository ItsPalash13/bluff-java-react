import { Navigate, Route, Routes, useParams } from 'react-router-dom'
import { useAuth } from './auth/useAuth'
import { allowsRegisteredAuth, requiresLogin } from './config'
import HomePage from './pages/HomePage'
import LoginPage from './pages/LoginPage'
import RoomPage from './pages/RoomPage'
import SignupPage from './pages/SignupPage'

function RequireAuth({ children }) {
  const { user, ready } = useAuth()
  if (!ready) {
    return (
      <main className="screen">
        <p className="status">Checking session…</p>
      </main>
    )
  }
  if (!user) {
    return <Navigate to="/login" replace />
  }
  return children
}

function Guarded({ children }) {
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
