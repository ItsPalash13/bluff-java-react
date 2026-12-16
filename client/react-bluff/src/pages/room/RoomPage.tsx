import Box from '@mui/material/Box'
import Typography from '@mui/material/Typography'
import * as roomsApi from '../../api/rooms'
import { themeSurfaceSx, useGameTheme } from '../../themes'
import RoomRealtimeProvider from '../../ws/RoomRealtimeProvider'
import RoomJoinGate from './components/RoomJoinGate'
import RoomSession from './RoomSession'
import { useRoomSession } from './useRoomSession'

const screenLayoutSx = {
  display: 'grid',
  placeItems: 'center',
  p: 3,
}

export default function RoomPage() {
  const { theme } = useGameTheme()
  const screenSx = { ...themeSurfaceSx(theme, 'room'), ...screenLayoutSx }
  const session = useRoomSession()
  const {
    roomCode,
    ready,
    user,
    isGuest,
    room,
    me,
    nameDraft,
    setNameDraft,
    avatarDraft,
    setAvatarDraftAndPersist,
    error,
    pending,
    loading,
    toasts,
    speechBubbles,
    game,
    hand,
    challengeResult,
    setChallengeResult,
    applyRoom,
    handleSocketEvent,
    leaveToJoinAfterReconnectFailure,
    leaveAfterRoomDenied,
    dismissFinishedGame,
    onJoin,
    onLeave,
    onRemoveMember,
    onStartGame,
    onPlayCards,
    onPassTurn,
    onChallenge,
    showPlayerSpeech,
    run,
  } = session

  if (!ready || loading) {
    return (
      <Box component="main" sx={screenSx}>
        <Typography color="common.white">Loading room…</Typography>
      </Box>
    )
  }

  if (!room) {
    const joinDisabled = pending || (!isGuest && !user)
    return (
      <RoomJoinGate
        roomCode={roomCode}
        isGuest={isGuest}
        userName={user?.name}
        nameDraft={nameDraft}
        onNameChange={setNameDraft}
        avatarDraft={avatarDraft}
        onAvatarChange={setAvatarDraftAndPersist}
        error={error}
        pending={pending}
        joinDisabled={joinDisabled}
        onJoin={onJoin}
      />
    )
  }

  return (
    <RoomRealtimeProvider
      roomCode={room.code}
      onEvent={handleSocketEvent}
      onRoomSync={applyRoom}
      onReconnectFailed={leaveToJoinAfterReconnectFailure}
      onRoomDenied={leaveAfterRoomDenied}
    >
      <RoomSession
        room={room}
        me={me}
        game={game}
        hand={hand}
        error={error}
        pending={pending}
        toasts={toasts}
        speechBubbles={speechBubbles}
        challengeResult={challengeResult}
        onClearChallengeResult={() => setChallengeResult(null)}
        onDismissFinishedGame={dismissFinishedGame}
        onLock={() => run(() => roomsApi.lockRoom(roomCode))}
        onUnlock={() => run(() => roomsApi.unlockRoom(roomCode))}
        onLeave={onLeave}
        onRemoveMember={onRemoveMember}
        onStartGame={onStartGame}
        onPlayCards={onPlayCards}
        onPassTurn={onPassTurn}
        onChallenge={onChallenge}
        onSpeechSent={(text) => {
          if (!me) {
            return
          }
          showPlayerSpeech({
            id: `local-${Date.now()}`,
            actorType: me.type,
            actorId: me.id,
            text,
          })
        }}
      />
    </RoomRealtimeProvider>
  )
}
