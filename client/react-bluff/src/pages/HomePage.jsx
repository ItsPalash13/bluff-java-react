import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'

export default function HomePage() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const [error, setError] = useState('')
  const [pending, setPending] = useState(false)

  async function onLogout() {
    setError('')
    setPending(true)
    try {
      await logout()
      navigate('/login', { replace: true })
    } catch (err) {
      setError(err.message || 'Could not log out')
      setPending(false)
    }
  }

  return (
    <main className="screen">
      <section className="card">
        <p className="eyebrow">Bluff</p>
        <h1>Welcome, {user.name}</h1>
        <p className="lede">You are signed in as {user.email}.</p>
        {error ? <p className="error">{error}</p> : null}
        <button type="button" onClick={onLogout} disabled={pending}>
          {pending ? 'Logging out…' : 'Log out'}
        </button>
      </section>
    </main>
  )
}
