package com.palashvishwas.games.spring_bluff.game.application.service;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.UnaryOperator;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.palashvishwas.games.spring_bluff.auth.authorization.domain.PermissionCodes;
import com.palashvishwas.games.spring_bluff.cards.domain.service.DeckDomainService;
import com.palashvishwas.games.spring_bluff.game.application.command.StartGameCommand;
import com.palashvishwas.games.spring_bluff.game.application.port.in.GameMembershipUseCase;
import com.palashvishwas.games.spring_bluff.game.application.port.in.StartGameUseCase;
import com.palashvishwas.games.spring_bluff.game.application.port.out.GameEventPublisher;
import com.palashvishwas.games.spring_bluff.game.application.port.out.GameRepository;
import com.palashvishwas.games.spring_bluff.game.application.result.GameRealtimeEvent;
import com.palashvishwas.games.spring_bluff.game.application.result.GameSnapshot;
import com.palashvishwas.games.spring_bluff.game.application.result.GameView;
import com.palashvishwas.games.spring_bluff.game.domain.model.Game;
import com.palashvishwas.games.spring_bluff.game.domain.model.GameParticipant;
import com.palashvishwas.games.spring_bluff.game.domain.model.GameSettings;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.ConflictException;
import com.palashvishwas.games.spring_bluff.room.application.command.RoomActorCommand;
import com.palashvishwas.games.spring_bluff.room.application.port.in.GetRoomUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.in.LockRoomUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.in.RoomPermissionPort;
import com.palashvishwas.games.spring_bluff.room.application.result.MemberView;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomDetailView;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMemberRole;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomStatus;

/**
 * Writes to a game: start, and following room membership/presence.
 * <p>
 * Per-room-code locks (not a global monitor). Events carry public state only (no hands).
 * Room lock is never held while taking a game lock (listeners publish after room unlock).
 */
@Service
public class GameLifecycleService implements StartGameUseCase, GameMembershipUseCase {

	private final RoomPermissionPort roomPermissions;
	private final GetRoomUseCase getRoomUseCase;
	private final LockRoomUseCase lockRoomUseCase;
	private final GameRepository gameRepository;
	private final GameEventPublisher eventPublisher;
	private final DeckDomainService deckService;
	private final Random random;
	private final ConcurrentHashMap<String, ReentrantLock> locks = new ConcurrentHashMap<>();

	public GameLifecycleService(
			RoomPermissionPort roomPermissions,
			GetRoomUseCase getRoomUseCase,
			LockRoomUseCase lockRoomUseCase,
			GameRepository gameRepository,
			GameEventPublisher eventPublisher,
			DeckDomainService deckService,
			@Qualifier("gameRandom") Random random) {
		this.roomPermissions = roomPermissions;
		this.getRoomUseCase = getRoomUseCase;
		this.lockRoomUseCase = lockRoomUseCase;
		this.gameRepository = gameRepository;
		this.eventPublisher = eventPublisher;
		this.deckService = deckService;
		this.random = random;
	}

	@Override
	public GameView start(StartGameCommand command) {
		roomPermissions.requireInRoom(command.actor(), command.roomId(), PermissionCodes.START_GAME);
		RoomDetailView room = getRoomUseCase.getForMember(command.roomId(), command.actor());

		Game game = createGame(room, command);
		try {
			// Same room, same admin: keep latecomers out while the game runs.
			lockRoomUseCase.lock(new RoomActorCommand(command.roomId(), command.actor()));
		} catch (RuntimeException ex) {
			withGameLock(room.code(), () -> {
				gameRepository.deleteByRoomCode(room.code());
				return null;
			});
			throw ex;
		}

		GameSnapshot snapshot = GameSnapshot.from(game);
		eventPublisher.publish(GameRealtimeEvent.of(GameRealtimeEvent.GAME_STARTED, snapshot, command.actor(), null));
		return GameView.of(game, command.actor());
	}

	private Game createGame(RoomDetailView room, StartGameCommand command) {
		return withGameLock(room.code(), () -> {
			if (room.status() != RoomStatus.OPEN) {
				throw new ConflictException("Room is not open");
			}

			List<MemberView> seated = room.members().stream()
					.filter(member -> member.role() != RoomMemberRole.SPECTATOR)
					.toList();
			if (seated.stream().anyMatch(member -> !member.online())) {
				throw new ConflictException("All players must be connected to start");
			}
			List<GameParticipant> participants = seated.stream()
					.map(member -> new GameParticipant(member.actor(), member.displayName()))
					.toList();

			Game game = Game.start(
					room.id(),
					room.code(),
					GameSettings.of(command.cardsPerPlayer()),
					participants,
					deckService,
					random,
					Instant.now());
			return gameRepository.saveIfNoActive(game)
					.orElseThrow(() -> new ConflictException("A game is already in progress"));
		});
	}

	@Override
	public void playerDisconnected(String roomCode, Actor actor) {
		change(roomCode, game -> game.markDisconnected(actor), GameRealtimeEvent.GAME_PLAYER_DISCONNECTED, actor, null);
	}

	@Override
	public void playerReconnected(String roomCode, Actor actor) {
		change(roomCode, game -> game.markConnected(actor), GameRealtimeEvent.GAME_PLAYER_RECONNECTED, actor, null);
	}

	@Override
	public void playerLeft(String roomCode, Actor actor, String reason) {
		change(roomCode, game -> game.removePlayer(actor, random), GameRealtimeEvent.GAME_PLAYER_REMOVED, actor, reason);
	}

	@Override
	public void roomClosed(String roomCode) {
		withGameLock(roomCode, () -> {
			gameRepository.deleteByRoomCode(roomCode);
			return null;
		});
	}

	private void change(String roomCode, UnaryOperator<Game> mutation, String eventType, Actor subject, String reason) {
		List<GameRealtimeEvent> events = withGameLock(roomCode, () -> {
			Game before = gameRepository.findByRoomCode(roomCode).orElse(null);
			if (before == null || !before.isInProgress()) {
				return List.of();
			}
			Game after = mutation.apply(before);
			if (after == before) {
				return List.of();
			}
			gameRepository.save(after);
			List<GameRealtimeEvent> published = new java.util.ArrayList<>();
			published.add(GameRealtimeEvent.of(eventType, GameSnapshot.from(after), subject, reason));
			if (!after.isInProgress()) {
				published.add(GameRealtimeEvent.of(GameRealtimeEvent.GAME_ABORTED, GameSnapshot.from(after), null, reason));
			}
			return published;
		});
		for (GameRealtimeEvent event : events) {
			eventPublisher.publish(event);
		}
	}

	private <T> T withGameLock(String roomCode, java.util.function.Supplier<T> action) {
		ReentrantLock lock = locks.computeIfAbsent(normalize(roomCode), ignored -> new ReentrantLock());
		lock.lock();
		try {
			return action.get();
		} finally {
			lock.unlock();
		}
	}

	private static String normalize(String roomCode) {
		return roomCode.trim().toUpperCase(Locale.ROOT);
	}
}
