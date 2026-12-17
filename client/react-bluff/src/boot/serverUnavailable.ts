type Listener = () => void

const listeners = new Set<Listener>()

/** Subscribe to “backend looks down” signals (503 / network). Returns unsubscribe. */
export function onServerUnavailable(listener: Listener): () => void {
  listeners.add(listener)
  return () => {
    listeners.delete(listener)
  }
}

/** Kick the health wait screen + poll until /api/health is OK again. */
export function notifyServerUnavailable(): void {
  listeners.forEach((listener) => listener())
}

export function isUnavailableStatus(status: number): boolean {
  return status === 502 || status === 503 || status === 504
}
