export const apiBaseUrl = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080'

/** Mirrors server IdentityMode: AUTHENTICATED | ANONYMOUS | OPTIONAL */
export const identityMode = (
  import.meta.env.VITE_IDENTITY_MODE ?? 'AUTHENTICATED'
).toUpperCase()

export const requiresLogin = identityMode === 'AUTHENTICATED'
export const allowsAnonymous = identityMode === 'ANONYMOUS' || identityMode === 'OPTIONAL'
export const allowsRegisteredAuth = identityMode === 'AUTHENTICATED' || identityMode === 'OPTIONAL'
