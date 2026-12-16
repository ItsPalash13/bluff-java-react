/** Layout math for a centered concave-down (∩) card fan — multi-row “rainbow” when large. */

import { useEffect, useState } from 'react'

export type HandFanMetrics = {
  cardWidth: number
  handMaxWidth: number
  preferredStep: number
  maxRotationDeg: number
  arcLiftPx: number
  selectedLiftPx: number
  /** Soft cap per rainbow row before splitting into another arc. */
  rowCapacity: number
  maxRows: number
  rowStackPx: number
  baseBottomPx: number
  baseHandHeight: number
}

/** Desktop / wide layout — same row split as phone (18 per arc). */
export const DESKTOP_HAND_FAN: HandFanMetrics = {
  cardWidth: 78,
  handMaxWidth: 720,
  preferredStep: 42,
  maxRotationDeg: 8,
  arcLiftPx: 11,
  selectedLiftPx: 14,
  rowCapacity: 18,
  maxRows: 3,
  rowStackPx: 44,
  baseBottomPx: 8,
  baseHandHeight: 148,
}

/** Phone / compact: smaller cards so more of the fan fits on short landscape. */
export const PHONE_HAND_FAN: HandFanMetrics = {
  cardWidth: 56,
  handMaxWidth: 560,
  preferredStep: 32,
  maxRotationDeg: 8,
  arcLiftPx: 8,
  selectedLiftPx: 10,
  rowCapacity: 18,
  maxRows: 3,
  rowStackPx: 30,
  baseBottomPx: 4,
  baseHandHeight: 100,
}

export const PHONE_LAYOUT_MQ = '(max-width: 720px), (max-height: 500px)'

export function getHandFanMetrics(isPhone: boolean): HandFanMetrics {
  return isPhone ? PHONE_HAND_FAN : DESKTOP_HAND_FAN
}

/** Narrow phones or short landscape (incl. portrait-rotated shell). */
export function useIsPhoneLayout(): boolean {
  const [isPhone, setIsPhone] = useState(() =>
    typeof window !== 'undefined' ? window.matchMedia(PHONE_LAYOUT_MQ).matches : false,
  )

  useEffect(() => {
    const mq = window.matchMedia(PHONE_LAYOUT_MQ)
    const sync = () => setIsPhone(mq.matches)
    sync()
    mq.addEventListener('change', sync)
    return () => mq.removeEventListener('change', sync)
  }, [])

  return isPhone
}

export function useHandFanMetrics(): HandFanMetrics {
  return getHandFanMetrics(useIsPhoneLayout())
}

export type HandFanPose = {
  x: number
  y: number
  rotate: number
  zIndex: number
}

export type HandFanSlotStyle = {
  transform: string
  zIndex: number
  bottom: number
}

/** Even row sizes, back→front. */
export function handFanRowSizes(count: number, metrics: HandFanMetrics = DESKTOP_HAND_FAN): number[] {
  if (count <= 0) {
    return []
  }
  if (count <= metrics.rowCapacity) {
    return [count]
  }
  const rowCount = Math.min(metrics.maxRows, Math.ceil(count / metrics.rowCapacity))
  const sizes: number[] = []
  let remaining = count
  for (let row = 0; row < rowCount; row += 1) {
    const rowsLeft = rowCount - row
    const size = Math.ceil(remaining / rowsLeft)
    sizes.push(size)
    remaining -= size
  }
  return sizes
}

export function handFanRowCount(count: number, metrics: HandFanMetrics = DESKTOP_HAND_FAN): number {
  return Math.max(1, handFanRowSizes(count, metrics).length)
}

export function handFanHeight(count: number, metrics: HandFanMetrics = DESKTOP_HAND_FAN): number {
  const rows = handFanRowCount(count, metrics)
  return metrics.baseHandHeight + (rows - 1) * metrics.rowStackPx
}

export function handFanPose(
  index: number,
  count: number,
  metrics: HandFanMetrics = DESKTOP_HAND_FAN,
): HandFanPose {
  if (count <= 1) {
    return { x: 0, y: 0, rotate: 0, zIndex: 1 }
  }

  const t = index / (count - 1)
  const centered = t * 2 - 1

  const usable = metrics.handMaxWidth - metrics.cardWidth
  const step = Math.min(metrics.preferredStep, usable / (count - 1))
  const x = (index - (count - 1) / 2) * step

  const halfSpan = ((count - 1) * step) / 2
  const spread = halfSpan <= 0 ? 0 : Math.min(1, halfSpan / (usable / 2))
  const y = -metrics.arcLiftPx * spread * (1 - centered * centered)
  const rotate = centered * metrics.maxRotationDeg * spread

  return {
    x,
    y,
    rotate,
    zIndex: index + 1,
  }
}

function locateInRows(globalIndex: number, rowSizes: number[]) {
  let remaining = globalIndex
  for (let row = 0; row < rowSizes.length; row += 1) {
    const size = rowSizes[row]
    if (remaining < size) {
      return { row, indexInRow: remaining, rowLength: size }
    }
    remaining -= size
  }
  const last = rowSizes.length - 1
  return { row: last, indexInRow: Math.max(0, rowSizes[last] - 1), rowLength: rowSizes[last] }
}

/**
 * Pose for card `globalIndex` in a multi-row rainbow.
 * Row 0 = back/top arc; last row = front/bottom arc.
 */
export function handFanStyle(
  globalIndex: number,
  totalCount: number,
  selected = false,
  metrics: HandFanMetrics = DESKTOP_HAND_FAN,
): HandFanSlotStyle {
  const rowSizes = handFanRowSizes(totalCount, metrics)
  const { row, indexInRow, rowLength } = locateInRows(globalIndex, rowSizes)
  const pose = handFanPose(indexInRow, rowLength, metrics)
  const rowCount = rowSizes.length
  const bottom = metrics.baseBottomPx + (rowCount - 1 - row) * metrics.rowStackPx
  const y = pose.y - (selected ? metrics.selectedLiftPx : 0)
  const zIndex = row * 100 + pose.zIndex
  return {
    transform: `translate(${pose.x}px, ${y}px) rotate(${pose.rotate}deg)`,
    zIndex,
    bottom,
  }
}

export const HAND_FAN_CARD_WIDTH = DESKTOP_HAND_FAN.cardWidth
export const HAND_FAN_WIDTH = DESKTOP_HAND_FAN.handMaxWidth
/** @deprecated Prefer handFanHeight(count, metrics). */
export const HAND_FAN_HEIGHT = DESKTOP_HAND_FAN.baseHandHeight
