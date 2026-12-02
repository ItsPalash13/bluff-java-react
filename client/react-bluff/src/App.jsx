import { Navigate, Route, Routes } from 'react-router-dom'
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
      <Route
        path="/rooms/:roomCode"
        element={
          <Guarded>
            <RoomPage />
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
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}
