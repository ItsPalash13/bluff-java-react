import { useEffect, useState } from 'react'
import { apiBaseUrl } from '../config'
import { whenBootFinished } from './bootLoader'

const POLL_MS = 900
const LABEL_ROTATE_MS = 4000
/** Require a few misses before flipping back to the wait screen (avoids blips). */
const FAIL_STREAK_TO_UNREADY = 2

const LOADING_LABELS = [
  'Shuffling the deck…',
  'Warming up the table…',
  'Dealing the vibes…',
  'Loading…',
]

const WAITING_LABELS = [
  'Waiting for server…',
  'Almost there…',
  'Checking the connection…',
  'Just a moment…',
  'Holding the line…',
  'Nearly ready…',
]

const FINISHING_LABELS = ['Almost ready…', 'Opening the lobby…', 'Here we go…']

type HealthBody = {
  status?: string
}

async function fetchHealthOk(): Promise<boolean> {
  try {
    const response = await fetch(`${apiBaseUrl}/api/health`, { credentials: 'include' })
    if (!response.ok) return false
    const body = (await response.json()) as HealthBody
    return String(body.status || '').toLowerCase() === 'ok'
  } catch {
    return false
  }
}

function pickLabel(pool: string[], tick: number): string {
  return pool[tick % pool.length] ?? pool[0]
}

/**
 * Frontend-owned backend wait: fake progress to 95%, then creep until /api/health is OK.
 * Keeps polling after ready; if health fails again, returns to the wait screen.
 */
export function useBackendHealth() {
  const [healthOk, setHealthOk] = useState(false)
  const [progress, setProgress] = useState(2)
  const [ready, setReady] = useState(false)
  const [labelTick, setLabelTick] = useState(0)
  const [htmlDone, setHtmlDone] = useState(
    () => Boolean(typeof window !== 'undefined' && window.__bluffBoot?.finished),
  )

  useEffect(() => {
    let active = true
    void whenBootFinished().then(() => {
      if (active) setHtmlDone(true)
    })
    return () => {
      active = false
    }
  }, [])

  useEffect(() => {
    if (!htmlDone) return

    let active = true
    let ok = false
    let failStreak = 0
    let value = 2

    async function poll() {
      if (!active) return
      const nextOk = await fetchHealthOk()
      if (!active) return

      if (nextOk) {
        failStreak = 0
        if (!ok) {
          ok = true
          value = 100
          setProgress(100)
          setHealthOk(true)
          setReady(true)
        }
      } else {
        failStreak += 1
        if (ok && failStreak >= FAIL_STREAK_TO_UNREADY) {
          ok = false
          value = Math.max(value, 95)
          setProgress(value)
          setHealthOk(false)
          setReady(false)
        } else if (!ok) {
          setHealthOk(false)
          setReady(false)
        }
      }
      window.setTimeout(poll, POLL_MS)
    }

    const timer = window.setInterval(() => {
      if (!active || ok) return
      if (value < 95) {
        value = Math.min(95, value + Math.max(0.55, (95 - value) * 0.045))
      } else {
        value = Math.min(99.2, value + 0.012)
      }
      setProgress(value)
    }, 80)

    const labelTimer = window.setInterval(() => {
      if (!active || ok) return
      setLabelTick((n) => n + 1)
    }, LABEL_ROTATE_MS)

    void poll()

    return () => {
      active = false
      window.clearInterval(timer)
      window.clearInterval(labelTimer)
    }
  }, [htmlDone])

  const label = ready
    ? 'Ready'
    : healthOk
      ? pickLabel(FINISHING_LABELS, labelTick)
      : progress >= 95
        ? pickLabel(WAITING_LABELS, labelTick)
        : pickLabel(LOADING_LABELS, labelTick)

  return { ready, healthOk, progress, label }
}
