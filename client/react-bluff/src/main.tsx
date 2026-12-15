import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router-dom'
import { CssBaseline, ThemeProvider } from '@mui/material'
import App from './App'
import FullscreenToggle from './components/FullscreenToggle'
import MusicToggle from './components/MusicToggle'
import { AuthProvider } from './auth/AuthProvider'
import { GameThemeProvider } from './gameThemes/GameThemeProvider'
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
        </AuthProvider>
      </BrowserRouter>
    </ThemeProvider>
  </StrictMode>,
)
