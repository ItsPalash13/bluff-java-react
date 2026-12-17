import { useEffect, useState } from 'react'

/** Keep showing “online” (green) for this long after the server reports offline. */
export const PRESENCE_OFFLINE_GRACE_MS = 5000

/**
 * Display online state with a disconnect grace period.
 * Going offline does not flip to red until `graceMs` of continuous offline;
 * coming back online clears the timer immediately.
 */
export function usePresenceOnline(online: boolean, graceMs = PRESENCE_OFFLINE_GRACE_MS): boolean {
  const [displayedOnline, setDisplayedOnline] = useState(online)

  useEffect(() => {
    if (online) {
      setDisplayedOnline(true)
      return undefined
    }
    const id = window.setTimeout(() => setDisplayedOnline(false), graceMs)
    return () => window.clearTimeout(id)
  }, [online, graceMs])

  return displayedOnline
}
