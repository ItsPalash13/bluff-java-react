import { isSoundEnabled } from './soundGate'

const PUT_CARDS_SRC = '/sounds/put-cards.mp3'
const CLICK_SRC = '/sounds/click.mp3'

/** Pool so rapid clicks don't wait for a single element's play() to finish. */
const POOL_SIZE = 3
const pools = new Map<string, HTMLAudioElement[]>()
const poolIndex = new Map<string, number>()

function makeAudio(src: string, volume: number) {
  const audio = new Audio(src)
  audio.preload = 'auto'
  audio.volume = volume
  // Warm decode so the first press isn't cold.
  void audio.load()
  return audio
}

function getPool(src: string, volume: number) {
  let pool = pools.get(src)
  if (!pool) {
    pool = Array.from({ length: POOL_SIZE }, () => makeAudio(src, volume))
    pools.set(src, pool)
    poolIndex.set(src, 0)
  }
  return pool
}

function playSfx(src: string, volume: number) {
  if (!isSoundEnabled()) {
    return
  }
  const pool = getPool(src, volume)
  const index = poolIndex.get(src) ?? 0
  const audio = pool[index]
  poolIndex.set(src, (index + 1) % pool.length)
  try {
    audio.pause()
    audio.currentTime = 0
    void audio.play().catch(() => {})
  } catch {
    // Ignore autoplay / decode races.
  }
}

/** Warm buffers so the first unmuted click isn't delayed. */
export function preloadSfx() {
  getPool(CLICK_SRC, 0.7)
  getPool(PUT_CARDS_SRC, 0.75)
}

/** One-shot SFX when cards are laid on the pile. */
export function playPutCards() {
  playSfx(PUT_CARDS_SRC, 0.75)
}

/** UI click for create/join/spectate/start game. */
export function playClick() {
  playSfx(CLICK_SRC, 0.7)
}
