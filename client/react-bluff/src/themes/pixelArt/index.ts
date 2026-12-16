import { cardBackUrls, faceCardUrl } from './cardAssets'
import { AVATARS, AVATARS_ROOT, DEFAULT_AVATAR_ID } from './avatars'
import { pixelChrome } from './chrome'
import type { GameTheme } from '../types'

const ROOT = '/Themes/Pixel-Art'
const CARDS_ROOT = `${ROOT}/cards_new`

const accent = '#e8b84a'
const text = '#f6efe4'
const muted = '#c4b5a0'
const namePlate = '#5c2d6e'
const panelBorder = 'rgb(232 184 74 / 55%)'

const pixelArt: GameTheme = {
  id: 'pixel-art',
  label: 'Pixel Art',
  homeBackgroundUrl: `${ROOT}/home-background-1.png`,
  roomBackgroundUrl: `${ROOT}/room-background.png`,
  gameBackgroundUrl: `${ROOT}/game-background-2.png`,
  cardsRoot: CARDS_ROOT,
  cardBackUrls: cardBackUrls(CARDS_ROOT),
  faceCardUrl: (rank, suit) => faceCardUrl(CARDS_ROOT, rank, suit),
  ambient: '#1a1210',
  accent,
  namePlate,
  panel: 'rgb(28 20 18 / 82%)',
  panelBorder,
  text,
  muted,
  chrome: pixelChrome({ accent, text, muted, namePlate, panelBorder }),
  avatarsRoot: AVATARS_ROOT,
  avatars: AVATARS,
  defaultAvatarId: DEFAULT_AVATAR_ID,
}

export default pixelArt
