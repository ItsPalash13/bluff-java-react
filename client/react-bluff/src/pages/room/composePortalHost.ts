/** Host for menus/portals that must stay inside `.app-orient` (browser fullscreen). */
export function getComposePortalHost(): HTMLElement | null {
  if (typeof document === 'undefined') {
    return null
  }
  return (document.querySelector('.app-orient') as HTMLElement | null) || document.body
}
