import { createContext } from 'react'
import type { AuthCredentials, SignupInput, User } from '../types'

export type AuthContextValue = {
  user: User | null
  ready: boolean
  signup: (input: SignupInput) => Promise<User>
  login: (input: AuthCredentials) => Promise<User>
  logout: () => Promise<void>
}

export const AuthContext = createContext<AuthContextValue | null>(null)
