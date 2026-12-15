import { DEFAULT_AVATAR_ID, isAvatarImageId } from '../gameThemes'

const COOKIE = 'bluff_avatar_image_id'
const MAX_AGE_SECONDS = 60 * 60 * 24 * 365

function readCookie(name: string): string | null {
  if (typeof document === 'undefined') {
    return null
  }
  const prefix = `${encodeURIComponent(name)}=`
  for (const part of document.cookie.split(';')) {
    const trimmed = part.trim()
    if (trimmed.startsWith(prefix)) {
      return decodeURIComponent(trimmed.slice(prefix.length))
    }
  }
  return null
}

export function getAvatarImageId(): string {
  const raw = readCookie(COOKIE)
  if (raw && isAvatarImageId(raw)) {
    return raw
  }
  return DEFAULT_AVATAR_ID
}

export function setAvatarImageId(avatarImageId: string): string {
  const id = isAvatarImageId(avatarImageId) ? avatarImageId : DEFAULT_AVATAR_ID
  if (typeof document !== 'undefined') {
    document.cookie = [
      `${encodeURIComponent(COOKIE)}=${encodeURIComponent(id)}`,
      'Path=/',
      `Max-Age=${MAX_AGE_SECONDS}`,
      'SameSite=Lax',
    ].join('; ')
  }
  return id
}
