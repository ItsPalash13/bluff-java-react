import { api } from './http'

export function signup({ name, email, password }) {
  return api('/api/auth/signup', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ name, email, password }),
  })
}

export function login({ email, password }) {
  const body = new URLSearchParams()
  body.set('username', email)
  body.set('password', password)
  return api('/api/auth/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body,
  })
}

export function session() {
  return api('/api/auth/session')
}

export function logout() {
  return api('/api/auth/logout', { method: 'POST' })
}
