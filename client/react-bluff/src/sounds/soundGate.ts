/** Shared mute for music + one-shot SFX (driven by the top sound FAB). */
let soundEnabled = false

export function setSoundEnabled(enabled: boolean) {
  soundEnabled = enabled
}

export function isSoundEnabled() {
  return soundEnabled
}
