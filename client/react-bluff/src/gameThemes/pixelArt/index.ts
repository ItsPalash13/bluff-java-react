import { cardBackUrls, faceCardUrl } from './cardAssets'
import type { GameTheme } from '../types'

const ROOT = '/Themes/Pixel-Art'
const CARDS_ROOT = `${ROOT}/cards_new`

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
  accent: '#e8b84a',
  namePlate: '#5c2d6e',
  panel: 'rgb(28 20 18 / 82%)',
  panelBorder: 'rgb(232 184 74 / 55%)',
  text: '#f6efe4',
  muted: '#c4b5a0',
}

export default pixelArt
export {
  PIXEL_AVATARS,
  DEFAULT_AVATAR_ID,
  avatarUrl,
  isAvatarImageId,
  type AvatarOption,
} from './avatars'
