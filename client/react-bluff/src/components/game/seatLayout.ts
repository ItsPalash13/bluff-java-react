/**
 * Opponent seats on an ellipse around the table.
 * Angle 0° = right, 90° = bottom, 180° = left, 270° = top (screen y-down).
 * Local player stays at the bottom UI strip, so opponents use the upper arc.
 */
export type SeatOffset = {
  left: string
  top: string
}

const RX = 42
const RY = 34
const CX = 50
const CY = 44

function polar(angleDeg: number): SeatOffset {
  const rad = (angleDeg * Math.PI) / 180
  return {
    left: `${CX + RX * Math.cos(rad)}%`,
    top: `${CY + RY * Math.sin(rad)}%`,
  }
}

/** Evenly spaced angles on the left → top → right arc (exclude bottom). */
function opponentAngles(count: number): number[] {
  if (count <= 0) return []
  if (count === 1) return [270]
  if (count === 2) return [200, 340]
  if (count === 3) return [180, 270, 0]
  // 4+ (future-proof): spread across upper three-quarters, skip bottom cone
  const start = 150
  const end = 30 + 360
  const span = end - start
  return Array.from({ length: count }, (_, i) => {
    const t = count === 1 ? 0.5 : i / (count - 1)
    return (start + span * t) % 360
  })
}

export function opponentSeatOffsets(opponentCount: number): SeatOffset[] {
  return opponentAngles(opponentCount).map(polar)
}
