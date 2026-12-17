import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router-dom'
import { CssBaseline, ThemeProvider } from '@mui/material'
import App from './App'
import FullscreenToggle from './components/FullscreenToggle'
import MusicToggle from './components/MusicToggle'
import { AuthProvider } from './auth/AuthProvider'
import { scheduleAssetWarmup } from './boot/assetWarmup'
import { markAppReady } from './boot/bootLoader'
import { ServerHealthProvider } from './boot/ServerHealthProvider'
import { GameThemeProvider } from './themes'
import MusicPlayerProvider from './sounds/MusicPlayerProvider'
import theme from './theme'
import './index.css'

const root = document.getElementById('root')
if (!root) {
  throw new Error('Root element #root not found')
}

createRoot(root).render(
  <StrictMode>
    <ThemeProvider theme={theme}>
      <CssBaseline />
      <BrowserRouter>
        <AuthProvider>
          <ServerHealthProvider>
            <GameThemeProvider>
              <MusicPlayerProvider>
                <div className="app-orient">
                  <App />
                  <div className="app-corner-dock">
                    <MusicToggle />
                    <FullscreenToggle />
                  </div>
                </div>
              </MusicPlayerProvider>
            </GameThemeProvider>
          </ServerHealthProvider>
        </AuthProvider>
      </BrowserRouter>
    </ThemeProvider>
  </StrictMode>,
)

// Dismiss the HTML splash as soon as React is running — don't wait on auth/backend.
// Backend wait is the frontend BootProgressPanel (middle step).
markAppReady()
// Warm images in the background; never block boot/health on them.
scheduleAssetWarmup()
