/** Pixel-Art avatar catalog. Ids are stored on the backend as `avatarImageId`. */

import type { AvatarOption } from '../types'

export type { AvatarOption }

export const AVATARS_ROOT = '/Themes/Pixel-Art/avatars'

export const AVATARS: AvatarOption[] = [
  { id: '01', label: 'Smoking man', file: '01_smoking_man.png' },
  { id: '02', label: 'Rose woman', file: '02_rose_woman.png' },
  { id: '03', label: 'Fedora man', file: '03_fedora_man.png' },
  { id: '04', label: 'Redhead woman', file: '04_redhead_woman.png' },
  { id: '05', label: 'Elder gentleman', file: '05_elder_gentleman.png' },
  { id: '06', label: 'Glasses man', file: '06_glasses_man.png' },
  { id: '07', label: 'Aviator woman', file: '07_aviator_woman.png' },
  { id: '08', label: 'Blond man', file: '08_blond_man.png' },
  { id: '09', label: 'Topknot man', file: '09_topknot_man.png' },
  { id: '10', label: 'Whitehair woman', file: '10_whitehair_woman.png' },
]

export const DEFAULT_AVATAR_ID = AVATARS[0].id
