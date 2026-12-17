import { useEffect, useState } from 'react'
import { apiBaseUrl } from '../config'
import { whenBootFinished } from './bootLoader'
import { onServerUnavailable } from './serverUnavailable'

const POLL_MS = 900
const LABEL_ROTATE_MS = 4000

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
 * Stops after the first 200/OK. Polls again only if an API reports 503/unavailable (or network fail).
 */
export function useBackendHealth() {
  const [healthOk, setHealthOk] = useState(false)
  const [progress, setProgress] = useState(2)
  const [ready, setReady] = useState(false)
  const [labelTick, setLabelTick] = useState(0)
  const [waitGeneration, setWaitGeneration] = useState(0)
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

  // Resume wait screen + health poll only when join/create/etc. hit 503 / network down.
  useEffect(() => {
    return onServerUnavailable(() => {
      setReady(false)
      setHealthOk(false)
      setProgress((p) => Math.max(p, 95))
      setWaitGeneration((n) => n + 1)
    })
  }, [])

  useEffect(() => {
    if (!htmlDone || ready) return

    let active = true
    let ok = false
    // Resume waits jump straight into the “waiting for server” band.
    let value = waitGeneration > 0 ? 95 : 2
    setProgress(value)

    async function poll() {
      if (!active || ok) return
      if (await fetchHealthOk()) {
        if (!active) return
        ok = true
        setHealthOk(true)
        value = 100
        setProgress(100)
        setReady(true)
        return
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
  }, [htmlDone, ready, waitGeneration])

  const label = ready
    ? 'Ready'
    : healthOk
      ? pickLabel(FINISHING_LABELS, labelTick)
      : progress >= 95
        ? pickLabel(WAITING_LABELS, labelTick)
        : pickLabel(LOADING_LABELS, labelTick)

  return { ready, healthOk, progress, label }
}
