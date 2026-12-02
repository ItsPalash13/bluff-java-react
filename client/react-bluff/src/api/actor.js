import { api } from './http'

export function getMe() {
  return api('/api/actor/me')
}
