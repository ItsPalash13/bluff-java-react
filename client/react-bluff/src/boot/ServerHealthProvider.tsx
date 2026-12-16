import { createContext, useContext, type ReactNode } from 'react'
import { useBackendHealth } from './useBackendHealth'

type ServerHealthValue = ReturnType<typeof useBackendHealth>

const ServerHealthContext = createContext<ServerHealthValue | null>(null)

export function ServerHealthProvider({ children }: { children: ReactNode }) {
  const value = useBackendHealth()
  return <ServerHealthContext.Provider value={value}>{children}</ServerHealthContext.Provider>
}

export function useServerHealth(): ServerHealthValue {
  const value = useContext(ServerHealthContext)
  if (!value) {
    throw new Error('useServerHealth must be used within ServerHealthProvider')
  }
  return value
}
