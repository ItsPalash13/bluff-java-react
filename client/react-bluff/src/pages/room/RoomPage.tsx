import { Link as RouterLink } from 'react-router-dom'
import Box from '@mui/material/Box'
import Link from '@mui/material/Link'
import * as roomsApi from '../../api/rooms'
import { isHtmlBootPending, isHtmlBootVisible } from '../../boot/bootLoader'
import BootWaitingScreen from '../../boot/BootWaitingScreen'
import { useServerHealth } from '../../boot/ServerHealthProvider'
import ButtonLoader from '../../components/ButtonLoader'
import { themeLinkColor, themeSurfaceSx, useGameTheme } from '../../themes'
import RoomRealtimeProvider from '../../ws/RoomRealtimeProvider'
import RoomJoinGate from './components/RoomJoinGate'
import RoomSession from './RoomSession'
import { useRoomSession } from './useRoomSession'

const screenLayoutSx = {
  display: 'grid',
  placeItems: 'center',
  p: 3,
}

/** Wait for backend health before mounting room session (avoids Failed to fetch on join). */
export default function RoomPage() {
  const { theme } = useGameTheme()
  const server = useServerHealth()
  const screenSx = { ...themeSurfaceSx(theme, 'room'), ...screenLayoutSx }

  if (!server.ready) {
    if (isHtmlBootPending() || isHtmlBootVisible()) {
      return <Box component="main" sx={screenSx} />
    }
    return <BootWaitingScreen progress={server.progress} label={server.label} />
  }

  return <RoomPageContent screenSx={screenSx} />
}

function RoomPageContent({ screenSx }: { screenSx: Record<string, unknown> }) {
  const { theme } = useGameTheme()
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
    onUpdateProfile,
    onStartGame,
    onPlayCards,
    onPassTurn,
    onChallenge,
    showPlayerSpeech,
    run,
  } = useRoomSession()

  if (!ready || loading) {
    return (
      <Box component="main" sx={{ ...screenSx, position: 'relative' }}>
        <Link
          component={RouterLink}
          to="/"
          sx={{
            position: 'absolute',
            top: 16,
            left: 16,
            zIndex: 5,
            fontWeight: 800,
            color: themeLinkColor(theme),
            textShadow: '0 1px 2px rgb(0 0 0 / 55%)',
          }}
        >
          Lobby
        </Link>
        <ButtonLoader size={28} />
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
        onUpdateProfile={onUpdateProfile}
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
