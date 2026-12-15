export type GameThemeId = 'pixel-art' | 'classic'

export type ThemeSurface = 'home' | 'room' | 'game'

export type GameTheme = {
  id: GameThemeId
  label: string
  /** Lobby / auth pages */
  homeBackgroundUrl: string
  /** Room waiting / feed pages */
  roomBackgroundUrl: string
  /** In-game table */
  gameBackgroundUrl: string
  /** Root folder for face + back card PNGs */
  cardsRoot: string
  /** Face-down backs used to draw the center pile */
  cardBackUrls: string[]
  /** Resolve a face-up card image URL for the hand */
  faceCardUrl: (rank: string, suit: string) => string | null
  /** Soft tint behind / around the table art */
  ambient: string
  /** Accent used for “your turn” glow and highlights */
  accent: string
  /** Seat name-plate background */
  namePlate: string
  /** Center pile / claim panel surface */
  panel: string
  /** Panel border */
  panelBorder: string
  /** Primary text on dark table UI */
  text: string
  /** Muted text on dark table UI */
  muted: string
}
