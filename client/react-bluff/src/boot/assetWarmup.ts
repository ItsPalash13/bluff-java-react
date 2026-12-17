import pixelArt from '../themes/pixelArt'
import { AVATARS, AVATARS_ROOT } from '../themes/pixelArt/avatars'

let scheduled = false

function warmUrl(url: string): Promise<void> {
  if (!url) return Promise.resolve()
  return new Promise((resolve) => {
    const img = new Image()
    img.decoding = 'async'
    img.onload = () => resolve()
    img.onerror = () => resolve()
    img.src = url
  })
}

function warmPriorityAssets() {
  // Surfaces the user hits first.
  return Promise.all([
    warmUrl(pixelArt.homeBackgroundUrl),
    warmUrl(pixelArt.roomBackgroundUrl),
    warmUrl('/favicon.png'),
    warmUrl('/bluff.png'),
  ])
}

function warmSecondaryAssets() {
  const tasks = [warmUrl(pixelArt.gameBackgroundUrl)]
  for (const avatar of AVATARS) {
    tasks.push(warmUrl(`${AVATARS_ROOT}/${avatar.file}`))
  }
  // One card back is enough for pile/hand chrome; faces load on demand in-game.
  const backs = pixelArt.cardBackUrls
  if (backs[0]) {
    tasks.push(warmUrl(backs[0]))
  }
  return Promise.all(tasks)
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
    void (async () => {
      await warmPriorityAssets()
      await new Promise<void>((resolve) => {
        runWhenIdle(() => {
          void warmSecondaryAssets().then(() => resolve())
        }, 2500)
      })
      console.log('[boot] asset warmup done')
    })()
  }, 400)
}
