import Box from '@mui/material/Box'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { avatarUrl, useGameTheme } from '../themes'

type AvatarPickerProps = {
  value: string
  onChange: (avatarImageId: string) => void
}

export default function AvatarPicker({ value, onChange }: AvatarPickerProps) {
  const { theme } = useGameTheme()
  const { avatar } = theme.chrome

  return (
    <Stack spacing={1} useFlexGap>
      <Typography
        variant="body2"
        color={avatar.labelColor ? undefined : 'text.secondary'}
        sx={avatar.labelColor ? { color: avatar.labelColor } : undefined}
      >
        Avatar
      </Typography>
      <Box
        sx={{
          display: 'grid',
          gridTemplateColumns: 'repeat(5, minmax(0, 1fr))',
          gap: 1,
        }}
      >
        {theme.avatars.map((option) => {
          const selected = option.id === value
          const src = avatarUrl(option.id)
          return (
            <Box
              key={option.id}
              component="button"
              type="button"
              title={option.label}
              aria-label={option.label}
              aria-pressed={selected}
              onClick={() => onChange(option.id)}
              sx={{
                p: 0.25,
                border: selected
                  ? `3px solid ${avatar.selectedBorder}`
                  : `2px solid ${avatar.idleBorder}`,
                borderRadius: avatar.radius,
                bgcolor: avatar.bgcolor,
                cursor: 'pointer',
                aspectRatio: '1',
                overflow: 'hidden',
                display: 'grid',
                placeItems: 'center',
                boxShadow: selected ? `0 0 0 2px ${avatar.selectedGlow}` : 'none',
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
