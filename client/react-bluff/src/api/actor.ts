import type { Actor } from '../types'
import { api } from './http'

export function getMe() {
  return api<Actor>('/api/actor/me')
}
