import Box from '@mui/material/Box'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { PIXEL_AVATARS, avatarUrl } from '../gameThemes'
import { useGameTheme } from '../gameThemes/GameThemeProvider'

type AvatarPickerProps = {
  value: string
  onChange: (avatarImageId: string) => void
}

export default function AvatarPicker({ value, onChange }: AvatarPickerProps) {
  const { theme } = useGameTheme()
  const pixel = theme.id === 'pixel-art'

  return (
    <Stack spacing={1} useFlexGap>
      <Typography variant="body2" color={pixel ? undefined : 'text.secondary'} sx={pixel ? { color: theme.muted } : undefined}>
        Avatar
      </Typography>
      <Box
        sx={{
          display: 'grid',
          gridTemplateColumns: 'repeat(5, minmax(0, 1fr))',
          gap: 1,
        }}
      >
        {PIXEL_AVATARS.map((avatar) => {
          const selected = avatar.id === value
          const src = avatarUrl(avatar.id)
          return (
            <Box
              key={avatar.id}
              component="button"
              type="button"
              title={avatar.label}
              aria-label={avatar.label}
              aria-pressed={selected}
              onClick={() => onChange(avatar.id)}
              sx={{
                p: 0.25,
                border: selected
                  ? `3px solid ${pixel ? theme.accent : 'primary.main'}`
                  : pixel
                    ? '2px solid rgb(232 184 74 / 35%)'
                    : '2px solid divider',
                borderRadius: pixel ? 0 : 1,
                bgcolor: pixel ? 'rgb(0 0 0 / 35%)' : '#fffdf8',
                cursor: 'pointer',
                aspectRatio: '1',
                overflow: 'hidden',
                display: 'grid',
                placeItems: 'center',
                boxShadow: selected ? `0 0 0 2px ${pixel ? theme.accent : '#1f6b4a'}44` : 'none',
              }}
            >
              {src ? (
                <Box
                  component="img"
                  src={src}
                  alt=""
                  draggable={false}
                  sx={{
                    width: '100%',
                    height: '100%',
                    objectFit: 'cover',
                    imageRendering: 'pixelated',
                    display: 'block',
                  }}
                />
              ) : null}
            </Box>
          )
        })}
      </Box>
    </Stack>
  )
}
