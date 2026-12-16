import type { Plugin } from 'vite'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

/** Soft-cache the HTML shell so revisit paints quickly. */
function htmlCacheHeaders(): Plugin {
  const apply = (_req: unknown, res: { setHeader: (k: string, v: string) => void }, next: () => void) => {
    res.setHeader('Cache-Control', 'public, max-age=300, stale-while-revalidate=86400')
    next()
  }
  return {
    name: 'html-cache-headers',
    configureServer(server) {
      server.middlewares.use((req, res, next) => {
        const url = req.url?.split('?')[0] || ''
        if (url === '/' || url.endsWith('.html')) {
          apply(req, res, next)
          return
        }
        next()
      })
    },
    configurePreviewServer(server) {
      server.middlewares.use((req, res, next) => {
        const url = req.url?.split('?')[0] || ''
        if (url === '/' || url.endsWith('.html')) {
          apply(req, res, next)
          return
        }
        next()
      })
    },
  }
}

export default defineConfig({
  plugins: [react(), htmlCacheHeaders()],
  define: {
    global: 'globalThis',
  },
  // TEMP: LAN access — revert to default (localhost) when done
  server: {
    host: '0.0.0.0',
    port: 5173,
  },
})
