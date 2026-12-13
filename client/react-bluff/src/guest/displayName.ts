const KEY = 'bluff.displayName'

export function getDisplayName(): string | null {
  const value = sessionStorage.getItem(KEY)
  return value && value.trim() ? value.trim() : null
}

export function setDisplayName(name: string): string | null {
  const trimmed = name.trim()
  if (!trimmed) {
    sessionStorage.removeItem(KEY)
    return null
  }
  sessionStorage.setItem(KEY, trimmed)
  return trimmed
}

export function clearDisplayName(): void {
  sessionStorage.removeItem(KEY)
}
