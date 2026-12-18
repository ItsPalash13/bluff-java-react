import { useEffect, useState, type FormEvent, type ReactNode } from 'react'
import { createPortal } from 'react-dom'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Fab from '@mui/material/Fab'
import Paper from '@mui/material/Paper'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import CloseIcon from '@mui/icons-material/Close'
import SendIcon from '@mui/icons-material/Send'
import ButtonLoader from '../../../components/ButtonLoader'
import ChatBubbleIcon from '../../../components/ChatBubbleIcon'
import ThemePicker from '../../../components/ThemePicker'
import UtilityMenu from '../../../components/UtilityMenu'
import { themeComposePaperSx, useGameTheme } from '../../../themes'
import { errorMessage } from '../../../lib/errorMessage'
import { useRoomRealtime } from '../../../ws/roomRealtimeContext'
import { getComposePortalHost } from '../composePortalHost'
import { useIsPhoneLayout } from '../game/handFan'

type RoomChatComposeProps = {
  variant: 'lobby' | 'game'
  onSpeechSent?: (text: string) => void
  /** Called when compose open state changes (for toast positioning). */
  onComposeOpenChange?: (open: boolean) => void
}

export default function RoomChatCompose({
  variant,
  onSpeechSent,
  onComposeOpenChange,
}: RoomChatComposeProps) {
  const { sendFeedItem } = useRoomRealtime()
  const { theme } = useGameTheme()
  const isPhone = useIsPhoneLayout()
  const [draft, setDraft] = useState('')
  const [composeOpen, setComposeOpen] = useState(false)
  const [composeError, setComposeError] = useState('')
  const [sending, setSending] = useState(false)

  useEffect(() => {
    if (!isPhone) {
      return
    }
    setComposeOpen(false)
    setComposeError('')
  }, [isPhone])

  useEffect(() => {
    onComposeOpenChange?.(composeOpen)
  }, [composeOpen, onComposeOpenChange])

  function submitSpeech(event: FormEvent) {
    event.preventDefault()
    const text = draft.trim()
    if (!text || sending) {
      return
    }
    setComposeError('')
    setSending(true)
    try {
      sendFeedItem(text)
      onSpeechSent?.(text)
      setDraft('')
      setComposeOpen(false)
    } catch (err) {
      setComposeError(errorMessage(err, 'Could not send'))
    } finally {
      setSending(false)
    }
  }

  const composeFormPaper = (
    <Paper component="form" onSubmit={submitSpeech} sx={themeComposePaperSx(theme)}>
      <TextField
        size="small"
        type="text"
        name="speech"
        placeholder="Say something…"
        value={draft}
        onChange={(event) => setDraft(event.target.value)}
        disabled={sending}
        autoComplete="off"
        autoFocus
        slotProps={{ htmlInput: { maxLength: 200 } }}
      />
      <Button type="submit" variant="contained" disabled={sending || !draft.trim()} aria-label="Send">
        {sending ? <ButtonLoader size={16} /> : <SendIcon fontSize="small" />}
      </Button>
      {composeError ? (
        <Typography variant="caption" color="error" sx={{ gridColumn: '1 / -1' }}>
          {composeError}
        </Typography>
      ) : null}
    </Paper>
  )

  /**
   * In-game: portal upright above the system keyboard (CSS rotate cannot move the keyboard).
   * Target `.app-orient` (not `document.body`) so the form stays visible in browser fullscreen.
   */
  const composePortalHost = getComposePortalHost()

  const chatFab = isPhone ? null : (
    <Fab
      size="medium"
      color="inherit"
      aria-label={composeOpen ? 'Close message' : 'Send message'}
      aria-expanded={composeOpen}
      onClick={() => {
        setComposeError('')
        setComposeOpen((open) => !open)
      }}
      sx={{
        bgcolor: theme.panel,
        color: theme.text,
        border: `1px solid ${theme.panelBorder}`,
        boxShadow: '0 8px 20px rgb(0 0 0 / 40%)',
        '&:hover': {
          bgcolor: theme.panel,
          borderColor: theme.accent,
          color: theme.accent,
        },
      }}
    >
      {composeOpen ? <CloseIcon /> : <ChatBubbleIcon />}
    </Fab>
  )

  const themeMenu = isPhone ? null : (
    <UtilityMenu>
      <ThemePicker />
    </UtilityMenu>
  )

  if (variant === 'game') {
    /** Phone: empty (timer / sound / fullscreen are top-right). Desktop: chat + theme. */
    const dock: ReactNode = isPhone ? null : (
      <Box className="game-orient__dock">
        {chatFab}
        {themeMenu}
      </Box>
    )
    const portal =
      !isPhone && composeOpen && composePortalHost
        ? createPortal(
            <Box
              sx={{
                position: 'fixed',
                left: 0,
                right: 0,
                bottom: 0,
                zIndex: 10000,
                display: 'flex',
                justifyContent: 'center',
                p: 1.5,
                pb: 'max(12px, env(safe-area-inset-bottom))',
                pointerEvents: 'none',
                '& > *': { pointerEvents: 'auto', width: 'min(420px, 100%)' },
              }}
            >
              {composeFormPaper}
            </Box>,
            composePortalHost,
          )
        : null
    return (
      <>
        {dock}
        {portal}
      </>
    )
  }

  /** Lobby: chat at bottom-right; sound / fullscreen stay on the global top-right dock. */
  const lobbyComposeForm = !isPhone && composeOpen ? composeFormPaper : null
  return (
    <Box className="page-corner-dock">
      {lobbyComposeForm}
      {isPhone ? null : (
        <>
          {chatFab}
          {themeMenu}
        </>
      )}
    </Box>
  )
}
