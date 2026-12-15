const KEY = 'bluff.displayName'

/** Fallback nicknames when the guest leaves the name field blank. */
export const SYSTEM_DISPLAY_NAMES = [
  'Dimitri',
  'Elena',
  'Marcus',
  'Sofia',
  'Kai',
  'Nora',
  'Leo',
  'Aisha',
  'Ravi',
  'Mira',
] as const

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

/** Use the typed name, or pick and persist a random system name when blank. */
export function resolveDisplayName(name: string): string {
  const trimmed = name.trim()
  if (trimmed) {
    sessionStorage.setItem(KEY, trimmed)
    return trimmed
  }
  const picked = pickSystemDisplayName()
  sessionStorage.setItem(KEY, picked)
  return picked
}

export function pickSystemDisplayName(): string {
  const index = Math.floor(Math.random() * SYSTEM_DISPLAY_NAMES.length)
  return SYSTEM_DISPLAY_NAMES[index]
}

export function clearDisplayName(): void {
  sessionStorage.removeItem(KEY)
}
