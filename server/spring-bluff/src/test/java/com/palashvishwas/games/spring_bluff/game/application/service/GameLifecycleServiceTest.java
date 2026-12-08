package com.palashvishwas.games.spring_bluff.game.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.palashvishwas.games.spring_bluff.auth.authorization.domain.PermissionCodes;
import com.palashvishwas.games.spring_bluff.cards.domain.service.DeckDomainService;
import com.palashvishwas.games.spring_bluff.game.adapter.out.memory.InMemoryGameRepository;
import com.palashvishwas.games.spring_bluff.game.application.command.StartGameCommand;
import com.palashvishwas.games.spring_bluff.game.application.port.out.GameEventPublisher;
import com.palashvishwas.games.spring_bluff.game.application.result.GameRealtimeEvent;
import com.palashvishwas.games.spring_bluff.game.application.result.GameView;
import com.palashvishwas.games.spring_bluff.game.domain.model.Game;
import com.palashvishwas.games.spring_bluff.game.domain.model.GameStatus;
import com.palashvishwas.games.spring_bluff.game.domain.model.PlayerStatus;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.UserActor;
import com.palashvishwas.games.spring_bluff.platform.exception.ConflictException;
import com.palashvishwas.games.spring_bluff.platform.exception.ForbiddenException;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;
import com.palashvishwas.games.spring_bluff.room.application.command.RoomActorCommand;
import com.palashvishwas.games.spring_bluff.room.application.port.in.GetRoomUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.in.LockRoomUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.in.RoomPermissionPort;
import com.palashvishwas.games.spring_bluff.room.application.result.MemberView;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomDetailView;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMemberRole;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomStatus;

class GameLifecycleServiceTest {

	private static final Instant T = Instant.parse("2026-01-01T00:00:00Z");
	private static final Long ROOM_ID = 10L;
	private static final String CODE = "ABCDEF";

	private final UserActor admin = UserActor.of(1L);
	private final UserActor bob = UserActor.of(2L);
	private final UserActor cara = UserActor.of(3L);

	private RoomPermissionPort permissions;
	private GetRoomUseCase getRoom;
	private LockRoomUseCase lockRoom;
	private InMemoryGameRepository repository;
	private GameEventPublisher publisher;
	private GameLifecycleService service;

	@BeforeEach
	void setUp() {
		permissions = mock(RoomPermissionPort.class);
		getRoom = mock(GetRoomUseCase.class);
		lockRoom = mock(LockRoomUseCase.class);
		repository = new InMemoryGameRepository();
		publisher = mock(GameEventPublisher.class);
		service = new GameLifecycleService(
				permissions, getRoom, lockRoom, repository, publisher, new DeckDomainService(), new Random(1));
	}

	private static MemberView member(Actor actor, RoomMemberRole role, boolean online) {
		return new MemberView(actor, "n" + actor.id(), role, online, T);
	}

	private RoomDetailView room(RoomStatus status, MemberView... members) {
		return new RoomDetailView(ROOM_ID, CODE, admin, false, status, 1L, List.of(members));
	}

	private void roomIs(RoomDetailView detail) {
		when(getRoom.getForMember(ROOM_ID, admin)).thenReturn(detail);
	}

	private RoomDetailView threeOnline() {
		return room(RoomStatus.OPEN,
				member(admin, RoomMemberRole.ROOM_ADMIN, true),
				member(bob, RoomMemberRole.PLAYER, true),
				member(cara, RoomMemberRole.PLAYER, true));
	}

	@Test
	void startDealsLocksRoomAndPublishesStartedWithoutHands() {
		roomIs(threeOnline());

		GameView view = service.start(new StartGameCommand(ROOM_ID, admin, 10));

		assertThat(view.game().status()).isEqualTo(GameStatus.IN_PROGRESS);
		assertThat(view.game().players()).hasSize(3);
		assertThat(view.game().players()).allSatisfy(p -> assertThat(p.cardCount()).isEqualTo(10));
		assertThat(view.hand()).hasSize(10);
		assertThat(view.game().outOfPlayCount()).isEqualTo(52 - 30);
		assertThat(repository.findByRoomCode(CODE)).isPresent();

		verify(permissions).requireInRoom(admin, ROOM_ID, PermissionCodes.START_GAME);
		verify(lockRoom).lock(new RoomActorCommand(ROOM_ID, admin));
		ArgumentCaptor<GameRealtimeEvent> event = ArgumentCaptor.forClass(GameRealtimeEvent.class);
		verify(publisher).publish(event.capture());
		assertThat(event.getValue().type()).isEqualTo(GameRealtimeEvent.GAME_STARTED);
	}

	@Test
	void startIgnoresSpectators() {
		roomIs(room(RoomStatus.OPEN,
				member(admin, RoomMemberRole.ROOM_ADMIN, true),
				member(bob, RoomMemberRole.PLAYER, true),
				member(cara, RoomMemberRole.SPECTATOR, false)));

		GameView view = service.start(new StartGameCommand(ROOM_ID, admin, 5));

		assertThat(view.game().players()).hasSize(2);
	}

	@Test
	void startRejectedWhenAnyPlayerOffline() {
		roomIs(room(RoomStatus.OPEN,
				member(admin, RoomMemberRole.ROOM_ADMIN, true),
				member(bob, RoomMemberRole.PLAYER, false)));

		assertThatThrownBy(() -> service.start(new StartGameCommand(ROOM_ID, admin, 5)))
				.isInstanceOf(ConflictException.class);
		verify(lockRoom, never()).lock(any());
	}

	@Test
	void startRejectedWithSinglePlayer() {
		roomIs(room(RoomStatus.OPEN, member(admin, RoomMemberRole.ROOM_ADMIN, true)));

		assertThatThrownBy(() -> service.start(new StartGameCommand(ROOM_ID, admin, 5)))
				.isInstanceOf(ValidationException.class);
		verify(lockRoom, never()).lock(any());
	}

	@Test
	void startRejectedWhenCardsExceedLimitForPlayers() {
		roomIs(threeOnline());

		assertThatThrownBy(() -> service.start(new StartGameCommand(ROOM_ID, admin, 18)))
				.isInstanceOf(ValidationException.class);
		assertThat(repository.findByRoomCode(CODE)).isEmpty();
	}

	@Test
	void startRejectedWhenRoomNotOpen() {
		roomIs(room(RoomStatus.CLOSED,
				member(admin, RoomMemberRole.ROOM_ADMIN, true),
				member(bob, RoomMemberRole.PLAYER, true)));

		assertThatThrownBy(() -> service.start(new StartGameCommand(ROOM_ID, admin, 5)))
				.isInstanceOf(ConflictException.class);
	}

	@Test
	void startRejectedWhileGameInProgress() {
		roomIs(threeOnline());
		service.start(new StartGameCommand(ROOM_ID, admin, 5));

		assertThatThrownBy(() -> service.start(new StartGameCommand(ROOM_ID, admin, 5)))
				.isInstanceOf(ConflictException.class);
	}

	@Test
	void startRollsBackGameWhenRoomLockFails() {
		roomIs(threeOnline());
		doThrow(new ConflictException("Room already locked"))
				.when(lockRoom).lock(new RoomActorCommand(ROOM_ID, admin));

		assertThatThrownBy(() -> service.start(new StartGameCommand(ROOM_ID, admin, 5)))
				.isInstanceOf(ConflictException.class);
		assertThat(repository.findByRoomCode(CODE)).isEmpty();
		verify(publisher, never()).publish(any());
	}

	@Test
	void startAllowedAgainAfterAbort() {
		roomIs(threeOnline());
		service.start(new StartGameCommand(ROOM_ID, admin, 5));
		service.playerLeft(CODE, bob, "LEAVE");
		service.playerLeft(CODE, cara, "LEAVE");
		assertThat(repository.findByRoomCode(CODE).orElseThrow().getStatus()).isEqualTo(GameStatus.ABORTED);

		GameView again = service.start(new StartGameCommand(ROOM_ID, admin, 5));

		assertThat(again.game().status()).isEqualTo(GameStatus.IN_PROGRESS);
	}

	@Test
	void startDeniedWithoutPermission() {
		doThrow(new ForbiddenException("Not allowed"))
				.when(permissions).requireInRoom(bob, ROOM_ID, PermissionCodes.START_GAME);

		assertThatThrownBy(() -> service.start(new StartGameCommand(ROOM_ID, bob, 5)))
				.isInstanceOf(ForbiddenException.class);
	}

	@Test
	void disconnectAndReconnectUpdatePlayerAndPublish() {
		roomIs(threeOnline());
		service.start(new StartGameCommand(ROOM_ID, admin, 5));

		service.playerDisconnected(CODE, bob);
		assertThat(statusOf(bob)).isEqualTo(PlayerStatus.DISCONNECTED);
		service.playerReconnected(CODE, bob);
		assertThat(statusOf(bob)).isEqualTo(PlayerStatus.ACTIVE);

		ArgumentCaptor<GameRealtimeEvent> events = ArgumentCaptor.forClass(GameRealtimeEvent.class);
		verify(publisher, org.mockito.Mockito.times(3)).publish(events.capture());
		assertThat(events.getAllValues()).extracting(GameRealtimeEvent::type).containsExactly(
				GameRealtimeEvent.GAME_STARTED,
				GameRealtimeEvent.GAME_PLAYER_DISCONNECTED,
				GameRealtimeEvent.GAME_PLAYER_RECONNECTED);
	}

	@Test
	void leftPlayerIsRemovedFromGameAndEventIsPublished() {
		roomIs(threeOnline());
		service.start(new StartGameCommand(ROOM_ID, admin, 10));

		service.playerLeft(CODE, bob, "GRACE_EXPIRED");

		Game game = repository.findByRoomCode(CODE).orElseThrow();
		assertThat(game.hasPlayer(bob)).isFalse();
		assertThat(game.getPlayers()).hasSize(2);
		assertThat(game.getOutOfPlay()).hasSize(22 + 10);
		ArgumentCaptor<GameRealtimeEvent> events = ArgumentCaptor.forClass(GameRealtimeEvent.class);
		verify(publisher, org.mockito.Mockito.times(2)).publish(events.capture());
		GameRealtimeEvent removed = events.getAllValues().get(1);
		assertThat(removed.type()).isEqualTo(GameRealtimeEvent.GAME_PLAYER_REMOVED);
		assertThat(removed.subject()).isEqualTo(bob);
		assertThat(removed.reason()).isEqualTo("GRACE_EXPIRED");
	}

	@Test
	void fallingBelowTwoPlayersPublishesRemovedThenAborted() {
		roomIs(room(RoomStatus.OPEN,
				member(admin, RoomMemberRole.ROOM_ADMIN, true),
				member(bob, RoomMemberRole.PLAYER, true)));
		service.start(new StartGameCommand(ROOM_ID, admin, 5));

		service.playerLeft(CODE, bob, "REMOVED");

		assertThat(repository.findByRoomCode(CODE).orElseThrow().getStatus()).isEqualTo(GameStatus.ABORTED);
		ArgumentCaptor<GameRealtimeEvent> events = ArgumentCaptor.forClass(GameRealtimeEvent.class);
		verify(publisher, org.mockito.Mockito.times(3)).publish(events.capture());
		assertThat(events.getAllValues()).extracting(GameRealtimeEvent::type).containsExactly(
				GameRealtimeEvent.GAME_STARTED,
				GameRealtimeEvent.GAME_PLAYER_REMOVED,
				GameRealtimeEvent.GAME_ABORTED);
	}

	@Test
	void spectatorLeavingDoesNotTouchTheGame() {
		roomIs(threeOnline());
		service.start(new StartGameCommand(ROOM_ID, admin, 5));

		service.playerLeft(CODE, UserActor.of(99L), "LEAVE");

		verify(publisher).publish(any());
	}

	@Test
	void roomClosedDropsTheGame() {
		roomIs(threeOnline());
		service.start(new StartGameCommand(ROOM_ID, admin, 5));

		service.roomClosed(CODE);

		assertThat(repository.findByRoomCode(CODE)).isEmpty();
	}

	@Test
	void membershipEventsWithoutAGameAreIgnored() {
		service.playerDisconnected(CODE, bob);
		service.playerLeft(CODE, bob, "LEAVE");

		verify(publisher, never()).publish(any());
	}

	private PlayerStatus statusOf(Actor actor) {
		return repository.findByRoomCode(CODE).orElseThrow().findPlayer(actor).orElseThrow().status();
	}
}
