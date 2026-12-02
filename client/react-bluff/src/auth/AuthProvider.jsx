import { useEffect, useMemo, useState } from 'react'
import * as authApi from '../api/auth'
import { allowsRegisteredAuth } from '../config'
import { AuthContext } from './auth-context'

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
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
      async signup(input) {
        await authApi.signup(input)
        await authApi.login({ email: input.email, password: input.password })
        const sessionUser = await authApi.session()
        setUser(sessionUser)
        return sessionUser
      },
      async login(input) {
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
