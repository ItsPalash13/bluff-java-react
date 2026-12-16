import { AVATARS, AVATARS_ROOT, DEFAULT_AVATAR_ID } from '../pixelArt/avatars'
import type { GameTheme } from '../types'
import { classicChrome } from './chrome'

/** Plain card back matching the pre-theme table look. */
const CLASSIC_BACK =
  'data:image/svg+xml,' +
  encodeURIComponent(
    `<svg xmlns="http://www.w3.org/2000/svg" width="64" height="88">
      <rect width="64" height="88" fill="#1e4f8c"/>
      <rect x="4" y="4" width="56" height="80" fill="none" stroke="#c9a227" stroke-width="2"/>
    </svg>`.replace(/\s+/g, ' '),
  )

/** Classic = original app look: solid green pages, text cards, no theme art. */
const classic: GameTheme = {
  id: 'classic',
  label: 'Classic',
  homeBackgroundUrl: '',
  roomBackgroundUrl: '',
  gameBackgroundUrl: '',
  cardsRoot: '',
  cardBackUrls: [CLASSIC_BACK],
  faceCardUrl: () => null,
  ambient: '#143028',
  accent: '#8a6a2f',
  namePlate: '#1f6b4a',
  panel: 'rgb(20 48 40 / 88%)',
  panelBorder: 'rgb(138 106 47 / 55%)',
  text: '#f6f1e7',
  muted: '#c4b5a0',
  chrome: classicChrome(),
  // Reuse pixel avatar catalog until classic has its own art.
  avatarsRoot: AVATARS_ROOT,
  avatars: AVATARS,
  defaultAvatarId: DEFAULT_AVATAR_ID,
}

export default classic
