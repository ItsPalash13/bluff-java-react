import type { Plugin } from 'vite'
import react from '@vitejs/plugin-react'
import { defineConfig, loadEnv } from 'vite'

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

function bindAllInterfaces(value: string | undefined) {
  return /^(1|true|yes)$/i.test(value ?? '')
}

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), 'VITE_')
  // Localhost only. Set VITE_BIND_ALL=true to listen on 0.0.0.0.
  const host = bindAllInterfaces(env.VITE_BIND_ALL) ? '0.0.0.0' : 'localhost'
  return {
    plugins: [react(), htmlCacheHeaders()],
    define: {
      global: 'globalThis',
    },
    server: {
      host,
      port: 5173,
    },
  }
})
