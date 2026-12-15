import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

export default defineConfig({
  plugins: [react()],
  define: {
    global: 'globalThis',
  },
  // TEMP: LAN access — revert to default (localhost) when done
  server: {
    host: '0.0.0.0',
    port: 5173,
  },
})
