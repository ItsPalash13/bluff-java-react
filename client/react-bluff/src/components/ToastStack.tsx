import Alert from '@mui/material/Alert'
import Stack from '@mui/material/Stack'

export type Toast = { id: number; text: string }

type ToastStackProps = {
  toasts: Toast[]
  inGame?: boolean
  /** Lobby only: lift stack when chat compose is open. */
  composeOpen?: boolean
}

export default function ToastStack({ toasts, inGame = false, composeOpen = false }: ToastStackProps) {
  return (
    <Stack
      spacing={1}
      useFlexGap
      className={inGame ? 'game-orient__toasts' : undefined}
      sx={
        inGame
          ? { width: 'min(280px, calc(100% - 32px))' }
          : {
              position: 'fixed',
              right: 16,
              bottom: composeOpen ? 140 : 80,
              zIndex: 20,
              width: 'min(calc(100% - 32px), 280px)',
            }
      }
      aria-live="polite"
    >
      {toasts.map((toast) => (
        <Alert
          key={toast.id}
          severity="info"
          variant="filled"
          sx={{ bgcolor: '#1c1915', color: '#f6f1e7' }}
        >
          {toast.text}
        </Alert>
      ))}
    </Stack>
  )
}
