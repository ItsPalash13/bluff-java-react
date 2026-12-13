import { useEffect, useMemo, useState, type ReactNode } from 'react'
import * as authApi from '../api/auth'
import { allowsRegisteredAuth } from '../config'
import type { AuthCredentials, SignupInput, User } from '../types'
import { AuthContext } from './auth-context'

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null)
  const [ready, setReady] = useState(false)

  useEffect(() => {
    let active = true
    if (!allowsRegisteredAuth) {
      setReady(true)
      return () => {
        active = false
      }
    }
    authApi
      .session()
      .then((sessionUser) => {
        if (active) setUser(sessionUser)
      })
      .catch(() => {
        if (active) setUser(null)
      })
      .finally(() => {
        if (active) setReady(true)
      })
    return () => {
      active = false
    }
  }, [])

  const value = useMemo(
    () => ({
      user,
      ready,
      async signup(input: SignupInput) {
        await authApi.signup(input)
        await authApi.login({ email: input.email, password: input.password })
        const sessionUser = await authApi.session()
        setUser(sessionUser)
        return sessionUser
      },
      async login(input: AuthCredentials) {
        await authApi.login(input)
        const sessionUser = await authApi.session()
        setUser(sessionUser)
        return sessionUser
      },
      async logout() {
        await authApi.logout()
        setUser(null)
      },
    }),
    [user, ready],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
