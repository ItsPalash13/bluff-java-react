import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react'
import { readCookie, writeCookie } from '../lib/cookies'
import {
  DEFAULT_GAME_THEME,
  getGameTheme,
  isGameThemeId,
  listGameThemes,
} from './registry'
import type { GameTheme, GameThemeId } from './types'

const GAME_THEME_COOKIE = 'bluff_game_theme'
const MAX_AGE_SECONDS = 60 * 60 * 24 * 365

function readGameThemePreference(): GameThemeId {
  const raw = readCookie(GAME_THEME_COOKIE)
  if (raw && isGameThemeId(raw)) {
    return raw
  }
  return DEFAULT_GAME_THEME
}

function writeGameThemePreference(themeId: GameThemeId) {
  writeCookie(GAME_THEME_COOKIE, themeId, MAX_AGE_SECONDS)
}

type GameThemeContextValue = {
  themeId: GameThemeId
  theme: GameTheme
  themes: GameTheme[]
  setThemeId: (id: GameThemeId) => void
}

const GameThemeContext = createContext<GameThemeContextValue | null>(null)

export function GameThemeProvider({ children }: { children: ReactNode }) {
  const [themeId, setThemeIdState] = useState<GameThemeId>(() => readGameThemePreference())

  const setThemeId = useCallback((id: GameThemeId) => {
    setThemeIdState(id)
    writeGameThemePreference(id)
  }, [])

  const theme = getGameTheme(themeId)

  useEffect(() => {
    document.body.style.backgroundColor = theme.ambient
  }, [theme.ambient])

  const value = useMemo<GameThemeContextValue>(
    () => ({
      themeId,
      theme,
      themes: listGameThemes(),
      setThemeId,
    }),
    [themeId, theme, setThemeId],
  )

  return <GameThemeContext.Provider value={value}>{children}</GameThemeContext.Provider>
}

export function useGameTheme() {
  const ctx = useContext(GameThemeContext)
  if (!ctx) {
    throw new Error('useGameTheme must be used within GameThemeProvider')
  }
  return ctx
}
