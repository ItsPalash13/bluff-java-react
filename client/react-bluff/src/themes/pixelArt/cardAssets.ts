const RANK_INDEX: Record<string, number> = {
  ACE: 0,
  TWO: 1,
  THREE: 2,
  FOUR: 3,
  FIVE: 4,
  SIX: 5,
  SEVEN: 6,
  EIGHT: 7,
  NINE: 8,
  TEN: 9,
  JACK: 10,
  QUEEN: 11,
  KING: 12,
}

/** Kerenel `cards_new` pack: each suit is a contiguous numbered run Ace→King. */
const KERENEL_SUIT: Record<string, { folder: string; start: number }> = {
  HEARTS: { folder: 'hearts', start: 1 },
  SPADES: { folder: 'spades', start: 15 },
  DIAMONDS: { folder: 'diamonds', start: 57 },
  CLUBS: { folder: 'clubs', start: 71 },
}

const BACK_COUNT = 9

function pad2(n: number) {
  return String(n).padStart(2, '0')
}

/** Face-card URL under `/Themes/Pixel-Art/cards_new/{suit}/{nn}_kerenel_Cards.png`. */
export function faceCardUrl(cardsRoot: string, rank: string, suit: string): string | null {
  const suitInfo = KERENEL_SUIT[suit]
  const rankIndex = RANK_INDEX[rank]
  if (!suitInfo || rankIndex == null) {
    return null
  }
  const id = pad2(suitInfo.start + rankIndex)
  return `${cardsRoot}/${suitInfo.folder}/${id}_kerenel_Cards.png`
}

/** Card-back URLs: `backs/card_back_1.png` … `card_back_9.png`. */
export function cardBackUrls(cardsRoot: string): string[] {
  return Array.from(
    { length: BACK_COUNT },
    (_, i) => `${cardsRoot}/backs/card_back_${i + 1}.png`,
  )
}
