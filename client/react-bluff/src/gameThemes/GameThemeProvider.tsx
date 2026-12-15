import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react'
import { getGameTheme, listGameThemes, type GameTheme, type GameThemeId } from './index'
import { readGameThemePreference, writeGameThemePreference } from './preference'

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
