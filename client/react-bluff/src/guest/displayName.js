const KEY = 'bluff.displayName'

export function getDisplayName() {
  const value = sessionStorage.getItem(KEY)
  return value && value.trim() ? value.trim() : null
}

export function setDisplayName(name) {
  const trimmed = name.trim()
  if (!trimmed) {
    sessionStorage.removeItem(KEY)
    return null
  }
  sessionStorage.setItem(KEY, trimmed)
  return trimmed
}

export function clearDisplayName() {
  sessionStorage.removeItem(KEY)
}
