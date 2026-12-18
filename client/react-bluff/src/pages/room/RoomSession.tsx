import { useCallback, useEffect, useLayoutEffect, useRef, useState } from 'react'
import Box from '@mui/material/Box'
import IconButton from '@mui/material/IconButton'
import ArrowBackIosNewIcon from '@mui/icons-material/ArrowBackIosNew'
import ToastStack, { type Toast } from '../../components/ToastStack'
import { actorKey } from '../../lib/actorKey'
import type { Actor, Game, PlayingCard, Room, RoomMember } from '../../types'
import { useRoomRealtime } from '../../ws/roomRealtimeContext'
import ChallengeResultPopup, {
  type ChallengeResultInfo,
} from './game/ChallengeResultPopup'
import GameTable from './game/GameTable'
// import RoomChatCompose from './components/RoomChatCompose'
import RoomLobby from './components/RoomLobby'

export type SpeechBubbleState = {
  id: string
  actorKey: string
  text: string
}

export type RoomSessionProps = {
  room: Room
  me: Actor | null
  game: Game | null
  hand: PlayingCard[]
  error: string
  pending: boolean
  toasts: Toast[]
  speechBubbles: SpeechBubbleState[]
  challengeResult: ChallengeResultInfo | null
  onClearChallengeResult: () => void
  /** Drop finished game so lobby is a clean “start new game” table (under / after podium). */
  onDismissFinishedGame: () => void
  onLock: () => void
  onUnlock: () => void
  onLeave: () => void
  onRemoveMember: (member: RoomMember) => void
  onUpdateProfile: (displayName: string, avatarImageId: string) => Promise<boolean>
  onStartGame: (cardsPerPlayer: number) => void
  onPlayCards: (cards: PlayingCard[], declaredRank?: string) => void
  onPassTurn: () => void
  onChallenge: () => void
  onSpeechSent?: (text: string) => void
}

export default function RoomSession({
  room,
  me,
  game,
  hand,
  error,
  pending,
  toasts,
  speechBubbles,
  challengeResult,
  onClearChallengeResult,
  onDismissFinishedGame,
  onLock,
  onUnlock,
  onLeave,
  onRemoveMember,
  onUpdateProfile,
  onStartGame,
  onPlayCards,
  onPassTurn,
  onChallenge,
  onSpeechSent: _onSpeechSent,
}: RoomSessionProps) {
  void _onSpeechSent
  const { fatal: socketFatal } = useRoomRealtime()
  const speechByActor = Object.fromEntries(
    speechBubbles.map((bubble) => [bubble.actorKey, bubble.text]),
  )
  const members = Array.isArray(room.members) ? room.members : []
  const myKey = me ? actorKey(me.type, me.id) : null
  const myMembership = myKey
    ? members.find((member) => actorKey(member.actorType, member.actorId) === myKey)
    : null
  const isSpectator = myMembership?.role === 'SPECTATOR'
  const gameOver = game?.status === 'FINISHED' || game?.status === 'ABORTED'
  const [podiumOpen, setPodiumOpen] = useState(false)
  const [podiumGame, setPodiumGame] = useState<Game | null>(null)
  const sawLiveGameRef = useRef(false)
  const gameInProgress = Boolean(game && !gameOver)

  // Track that this session played a live game (so late joiners never get a podium).
  useEffect(() => {
    if (game && !gameOver) {
      sawLiveGameRef.current = true
    }
    if (!game && !podiumGame) {
      sawLiveGameRef.current = false
    }
  }, [game, gameOver, podiumGame])

  // Snapshot + open lobby podium after challenge reveal (podium is lobby-only).
  useLayoutEffect(() => {
    if (!gameOver || !game) {
      return
    }
    if (!sawLiveGameRef.current) {
      return
    }
    if (challengeResult) {
      return
    }
    if (!podiumGame) {
      setPodiumGame(game)
    }
    setPodiumOpen(true)
    // Drop finished game so the lobby Deal / Start new game controls are live underneath.
    onDismissFinishedGame()
  }, [gameOver, game, challengeResult, podiumGame, onDismissFinishedGame])

  // New deal wipes any leftover podium.
  useEffect(() => {
    if (!gameInProgress) {
      return
    }
    setPodiumOpen(false)
    setPodiumGame(null)
  }, [gameInProgress])

  const dismissPodium = useCallback(() => {
    setPodiumOpen(false)
    // Keep podiumGame so the lobby still shows “Start new game” until the next deal.
  }, [])

  // Finished games leave the shell — lobby + podium (or Start new game after Back).
  const stayOnTable = Boolean(gameInProgress || challengeResult)
  const tableGame = game

  if (stayOnTable && tableGame) {
    return (
      <Box component="main" className="game-orient">
        {/* Relative shell so disablePortal dialogs cover / rotate with the table. */}
        <Box sx={{ position: 'relative', width: '100%', height: '100%' }}>
          <GameTable
            game={tableGame}
            hand={hand}
            me={me}
            watchOnly={isSpectator || Boolean(challengeResult) || gameOver}
            pending={pending || Boolean(challengeResult)}
            speechByActor={speechByActor}
            onPlayCards={onPlayCards}
            onPassTurn={onPassTurn}
            onChallenge={onChallenge}
            header={
              <IconButton
                className="game-table__back"
                aria-label="Leave room"
                disabled={pending}
                onClick={onLeave}
                sx={{
                  width: 40,
                  height: 40,
                  color: 'var(--gt-text)',
                  bgcolor: 'var(--gt-panel)',
                  border: '1px solid var(--gt-panel-border)',
                  boxShadow: '0 4px 12px rgb(0 0 0 / 35%)',
                  '&:hover': {
                    bgcolor: 'var(--gt-panel)',
                    borderColor: 'var(--gt-accent)',
                    color: 'var(--gt-accent)',
                  },
                }}
              >
                <ArrowBackIosNewIcon fontSize="small" />
              </IconButton>
            }
          />
          <ChallengeResultPopup result={challengeResult} onDone={onClearChallengeResult} />
          {/* Chat compose disabled for now — claim bubbles cover this space.
          <RoomChatCompose
            variant="game"
            onSpeechSent={onSpeechSent}
            onComposeOpenChange={setComposeOpen}
          />
          */}
          <ToastStack toasts={toasts} inGame composeOpen={false} />
        </Box>
      </Box>
    )
  }

  return (
    <RoomLobby
      room={room}
      me={me}
      error={error}
      pending={pending}
      toasts={toasts}
      speechByActor={speechByActor}
      socketFatal={socketFatal}
      podiumGame={podiumGame}
      podiumOpen={podiumOpen}
      onDismissPodium={dismissPodium}
      onLock={onLock}
      onUnlock={onUnlock}
      onLeave={onLeave}
      onRemoveMember={onRemoveMember}
      onUpdateProfile={onUpdateProfile}
      onStartGame={onStartGame}
      // onSpeechSent={_onSpeechSent}
    />
  )
}
