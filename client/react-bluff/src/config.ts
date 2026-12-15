/** Prefer same host as the page so phone/LAN clients hit this machine, not their own localhost. */
function defaultApiBaseUrl() {
  if (typeof window !== 'undefined' && window.location?.hostname) {
    return `${window.location.protocol}//${window.location.hostname}:8080`
  }
  return 'http://localhost:8080'
}

// TEMP: leave VITE_API_BASE_URL unset (or comment .env) so LAN uses page hostname
export const apiBaseUrl = import.meta.env.VITE_API_BASE_URL || defaultApiBaseUrl()

export const wsUrl = (() => {
  if (import.meta.env.VITE_WS_URL) {
    return import.meta.env.VITE_WS_URL
  }
  const base = new URL(apiBaseUrl)
  base.protocol = base.protocol === 'https:' ? 'wss:' : 'ws:'
  base.pathname = '/ws'
  base.search = ''
  base.hash = ''
  return base.toString()
})()

/** Mirrors server IdentityMode: AUTHENTICATED | ANONYMOUS | OPTIONAL */
export const identityMode = (
  import.meta.env.VITE_IDENTITY_MODE ?? 'AUTHENTICATED'
).toUpperCase()

export const requiresLogin = identityMode === 'AUTHENTICATED'
export const allowsAnonymous = identityMode === 'ANONYMOUS' || identityMode === 'OPTIONAL'
export const allowsRegisteredAuth =
  identityMode === 'AUTHENTICATED' || identityMode === 'OPTIONAL'
