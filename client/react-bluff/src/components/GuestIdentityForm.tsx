import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import AvatarPicker from './AvatarPicker'

type GuestIdentityFormProps = {
  name: string
  onNameChange: (name: string) => void
  avatarImageId: string
  onAvatarChange: (avatarImageId: string) => void
  showName?: boolean
  nameAutoFocus?: boolean
}

export default function GuestIdentityForm({
  name,
  onNameChange,
  avatarImageId,
  onAvatarChange,
  showName = true,
  nameAutoFocus = false,
}: GuestIdentityFormProps) {
  return (
    <Stack spacing={1.5} useFlexGap>
      {showName ? (
        <TextField
          label="Name"
          type="text"
          name="displayName"
          autoComplete="nickname"
          value={name}
          onChange={(event) => onNameChange(event.target.value)}
          placeholder="Leave blank for a random name"
          autoFocus={nameAutoFocus}
        />
      ) : null}
      <AvatarPicker value={avatarImageId} onChange={onAvatarChange} />
    </Stack>
  )
}
