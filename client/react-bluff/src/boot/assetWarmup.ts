import pixelArt from '../themes/pixelArt'
import { AVATARS, AVATARS_ROOT } from '../themes/pixelArt/avatars'

let scheduled = false

function warmUrl(url: string) {
  if (!url) return
  const img = new Image()
  img.decoding = 'async'
  img.src = url
}

function warmPriorityAssets() {
  // Surfaces the user hits first.
  warmUrl(pixelArt.homeBackgroundUrl)
  warmUrl(pixelArt.roomBackgroundUrl)
  warmUrl('/favicon.png')
  warmUrl('/bluff.png')
}

function warmSecondaryAssets() {
  warmUrl(pixelArt.gameBackgroundUrl)
  for (const avatar of AVATARS) {
    warmUrl(`${AVATARS_ROOT}/${avatar.file}`)
  }
  // One card back is enough for pile/hand chrome; faces load on demand in-game.
  const backs = pixelArt.cardBackUrls
  if (backs[0]) {
    warmUrl(backs[0])
  }
}

function runWhenIdle(task: () => void, timeoutMs: number) {
  const ric = window.requestIdleCallback?.bind(window)
  if (ric) {
    ric(() => task(), { timeout: timeoutMs })
    return
  }
  window.setTimeout(task, timeoutMs)
}

/**
 * Fire-and-forget image warmup after the UI is up.
 * Does not block boot, health, or routing.
 */
export function scheduleAssetWarmup() {
  if (scheduled || typeof window === 'undefined') {
    return
  }
  scheduled = true
  // Let first paint / health UI win the network briefly.
  window.setTimeout(() => {
    warmPriorityAssets()
    runWhenIdle(warmSecondaryAssets, 2500)
  }, 400)
}
