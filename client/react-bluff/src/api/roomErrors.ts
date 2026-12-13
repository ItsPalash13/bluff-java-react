import { ApiError } from './http'

/** User-facing copy for join / spectate failures. */
export function joinRoomErrorMessage(
  err: unknown,
  { asSpectator = false }: { asSpectator?: boolean } = {},
): string {
  const fallback = asSpectator ? 'Could not join as spectator' : 'Could not join room'
  if (!(err instanceof ApiError)) {
    return err instanceof Error ? err.message || fallback : fallback
  }

  const raw = (err.message || '').trim()
  const lower = raw.toLowerCase()

  if (err.status === 404 || lower.includes('no room found') || lower.includes('room not found')) {
    return 'No room found with that code. Check the code and try again.'
  }
  if (err.status === 409 && lower.includes('locked')) {
    return 'This room is locked. Ask the host to unlock it before you can join.'
  }
  if (err.status === 409 && (lower.includes('closed') || lower.includes('no longer'))) {
    return raw || 'This room is closed and no longer accepting joins.'
  }
  if (err.status === 409 && lower.includes('spectator')) {
    return raw || 'Game already in progress — join as a spectator.'
  }
  if (err.status === 403) {
    return 'You do not have permission to join this room.'
  }

  return raw || fallback
}
