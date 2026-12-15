import type { GameTheme } from '../../gameThemes'

type CardPileProps = {
  count: number
  lastPlayCount?: number
  theme: GameTheme
}

/** How many face-down cards to render for a given pile size (cap for performance). */
function visibleStackSize(count: number) {
  if (count <= 0) return 0
  if (count === 1) return 1
  if (count <= 3) return count
  if (count <= 8) return Math.min(count, 5)
  return Math.min(8, 3 + Math.ceil(count / 8))
}

/** Small jitter so the pile looks stacked, not perfectly aligned. */
const STACK_JITTER = [
  { x: 0, y: 0, r: -2 },
  { x: 3, y: -2, r: 4 },
  { x: -4, y: 1, r: -5 },
  { x: 5, y: 3, r: 3 },
  { x: -2, y: -3, r: 6 },
  { x: 4, y: 2, r: -3 },
  { x: -5, y: 0, r: 2 },
  { x: 2, y: 4, r: -6 },
]

export default function CardPile({ count, lastPlayCount, theme }: CardPileProps) {
  const backs = theme.cardBackUrls
  const stackSize = visibleStackSize(count)
  const empty = count <= 0

  return (
    <div
      className={empty ? 'card-pile card-pile--empty' : 'card-pile'}
      aria-label={empty ? 'Empty play pile' : `Play pile, ${count} cards`}
    >
      <div className="card-pile__stack">
        {empty ? (
          <div className="card-pile__ghost" aria-hidden />
        ) : (
          Array.from({ length: stackSize }, (_, index) => {
            const jitter = STACK_JITTER[index % STACK_JITTER.length]
            const src = backs[index % backs.length]
            const isTop = index === stackSize - 1
            return (
              <img
                key={`${src}-${index}`}
                className={isTop ? 'card-pile__card card-pile__card--top' : 'card-pile__card'}
                src={src}
                alt=""
                draggable={false}
                style={{
                  transform: `translate(${jitter.x}px, ${jitter.y - index * 1.5}px) rotate(${jitter.r}deg)`,
                  zIndex: index + 1,
                }}
              />
            )
          })
        )}
      </div>
      <div className="card-pile__badge">
        <span className="card-pile__count">{count}</span>
        {lastPlayCount ? <span className="card-pile__last">+{lastPlayCount}</span> : null}
      </div>
    </div>
  )
}
