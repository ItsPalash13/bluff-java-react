export type BluffBoot = {
  finished: boolean
  markAppReady: () => void
  whenFinished: Promise<void>
}

declare global {
  interface Window {
    __bluffBoot?: BluffBoot
  }
}

/** Tell the cached HTML shell that React/auth is ready. */
export function markAppReady(): void {
  window.__bluffBoot?.markAppReady()
}

export function whenBootFinished(): Promise<void> {
  return window.__bluffBoot?.whenFinished ?? Promise.resolve()
}

export function isHtmlBootVisible(): boolean {
  const hold = document.getElementById('boot-hold')
  return Boolean(hold && hold.classList.contains('boot-hold--loading'))
}

/** True while the HTML splash is still covering the app. */
export function isHtmlBootPending(): boolean {
  return Boolean(document.getElementById('boot-hold') && !window.__bluffBoot?.finished)
}
