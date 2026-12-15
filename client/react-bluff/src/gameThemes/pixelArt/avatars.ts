/** Pixel-Art avatar catalog. Ids are stored on the backend as `avatarImageId`. */

export type AvatarOption = {
  id: string
  label: string
  file: string
}

const AVATARS_ROOT = '/Themes/Pixel-Art/avatars'

export const PIXEL_AVATARS: AvatarOption[] = [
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

export const DEFAULT_AVATAR_ID = PIXEL_AVATARS[0].id

export function avatarUrl(avatarImageId: string | null | undefined): string | null {
  if (!avatarImageId) {
    return null
  }
  const match = PIXEL_AVATARS.find((avatar) => avatar.id === avatarImageId)
  if (!match) {
    return null
  }
  return `${AVATARS_ROOT}/${match.file}`
}

export function isAvatarImageId(value: string): boolean {
  return PIXEL_AVATARS.some((avatar) => avatar.id === value)
}
