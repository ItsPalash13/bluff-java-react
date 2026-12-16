import { DEFAULT_AVATAR_ID, isAvatarImageId } from '../themes'
import { readCookie, writeCookie } from '../lib/cookies'

const COOKIE = 'bluff_avatar_image_id'
const MAX_AGE_SECONDS = 60 * 60 * 24 * 365

export function getAvatarImageId(): string {
  const raw = readCookie(COOKIE)
  if (raw && isAvatarImageId(raw)) {
    return raw
  }
  return DEFAULT_AVATAR_ID
}

export function setAvatarImageId(avatarImageId: string): string {
  const id = isAvatarImageId(avatarImageId) ? avatarImageId : DEFAULT_AVATAR_ID
  writeCookie(COOKIE, id, MAX_AGE_SECONDS)
  return id
}
