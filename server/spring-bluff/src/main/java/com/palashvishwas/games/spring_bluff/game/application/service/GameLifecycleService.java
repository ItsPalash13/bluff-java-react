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
import com.palashvishwas.games.spring_bluff.game.application.command.ChallengeCommand;
import com.palashvishwas.games.spring_bluff.game.application.command.PassTurnCommand;
import com.palashvishwas.games.spring_bluff.game.application.command.PlayCardsCommand;
import com.palashvishwas.games.spring_bluff.game.application.command.StartGameCommand;
import com.palashvishwas.games.spring_bluff.game.application.port.in.ChallengeUseCase;
import com.palashvishwas.games.spring_bluff.game.application.port.in.GameMembershipUseCase;
import com.palashvishwas.games.spring_bluff.game.application.port.in.HandleTurnTimeoutUseCase;
import com.palashvishwas.games.spring_bluff.game.application.port.in.PassTurnUseCase;
import com.palashvishwas.games.spring_bluff.game.application.port.in.PlayCardsUseCase;
import com.palashvishwas.games.spring_bluff.game.application.port.in.StartGameUseCase;
import com.palashvishwas.games.spring_bluff.game.domain.model.ChallengeResolution;
import com.palashvishwas.games.spring_bluff.game.application.port.out.GameEventPublisher;
import com.palashvishwas.games.spring_bluff.game.application.port.out.GameRepository;
import com.palashvishwas.games.spring_bluff.game.application.port.out.GameTurnTimerPort;
import com.palashvishwas.games.spring_bluff.game.application.result.GameRealtimeEvent;
import com.palashvishwas.games.spring_bluff.game.application.result.GameSnapshot;
import com.palashvishwas.games.spring_bluff.game.application.result.GameView;
import com.palashvishwas.games.spring_bluff.game.domain.model.Game;
import com.palashvishwas.games.spring_bluff.game.domain.model.GameParticipant;
import com.palashvishwas.games.spring_bluff.game.domain.model.GameSettings;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.ConflictException;
import com.palashvishwas.games.spring_bluff.platform.exception.NotFoundException;
import com.palashvishwas.games.spring_bluff.room.application.port.in.GetRoomUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.in.RoomPermissionPort;
import com.palashvishwas.games.spring_bluff.room.application.result.MemberView;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomDetailView;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMemberRole;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomStatus;

/**
 * Writes to a game: start, play, timeouts, and following room membership/presence.
 * <p>
 * Per-room-code locks (not a global monitor). Events carry public state only (no hands).
 * Room lock is never held while taking a game lock (listeners publish after room unlock).
 */
@Service
public class GameLifecycleService
		implements StartGameUseCase,
				PlayCardsUseCase,
				PassTurnUseCase,
				ChallengeUseCase,
				GameMembershipUseCase,
				HandleTurnTimeoutUseCase {

	private final RoomPermissionPort roomPermissions;
	private final GetRoomUseCase getRoomUseCase;
	private final GameRepository gameRepository;
	private final GameEventPublisher eventPublisher;
	private final GameTurnTimerPort turnTimer;
	private final DeckDomainService deckService;
	private final Random random;
	private final ConcurrentHashMap<String, ReentrantLock> locks = new ConcurrentHashMap<>();

	public GameLifecycleService(
			RoomPermissionPort roomPermissions,
			GetRoomUseCase getRoomUseCase,
			GameRepository gameRepository,
			GameEventPublisher eventPublisher,
			GameTurnTimerPort turnTimer,
			DeckDomainService deckService,
			@Qualifier("gameRandom") Random random) {
		this.roomPermissions = roomPermissions;
		this.getRoomUseCase = getRoomUseCase;
		this.gameRepository = gameRepository;
		this.eventPublisher = eventPublisher;
		this.turnTimer = turnTimer;
		this.deckService = deckService;
		this.random = random;
	}

	@Override
	public GameView start(StartGameCommand command) {
		roomPermissions.requireInRoom(command.actor(), command.roomId(), PermissionCodes.START_GAME);
		RoomDetailView room = getRoomUseCase.getForMember(command.roomId(), command.actor());

		// Room stays unlocked by default so spectators can watch; admin may lock to bar all joins.
		// Player join is blocked separately while a game is in progress.
		Game game = createGame(room, command);
		turnTimer.sync(game);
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
					.map(member -> new GameParticipant(
							member.actor(),
							member.displayName(),
							member.avatarImageId()))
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
	public GameView play(PlayCardsCommand command) {
		String roomCode = normalize(command.roomCode());
		List<GameRealtimeEvent> events = new java.util.ArrayList<>();
		GameView view = withGameLock(roomCode, () -> {
			Game before = gameRepository.findByRoomCode(roomCode)
					.orElseThrow(() -> new NotFoundException("No game in this room"));
			if (!before.isInProgress()) {
				throw new ConflictException("Game is not in progress");
			}
			if (!before.hasPlayer(command.actor())) {
				throw new ConflictException("Not a player in this game");
			}
			Game after = before.play(command.actor(), command.cards(), command.declaredRank(), Instant.now());
			gameRepository.save(after);
			turnTimer.sync(after);
			events.add(GameRealtimeEvent.of(
					GameRealtimeEvent.GAME_CARDS_PLAYED,
					GameSnapshot.from(after),
					command.actor(),
					command.declaredRank() != null ? "DECLARE" : "COVER"));
			appendEndedIfNeeded(events, after);
			return GameView.of(after, command.actor());
		});
		for (GameRealtimeEvent event : events) {
			eventPublisher.publish(event);
		}
		return view;
	}

	@Override
	public GameView pass(PassTurnCommand command) {
		String roomCode = normalize(command.roomCode());
		List<GameRealtimeEvent> events = new java.util.ArrayList<>();
		GameView view = withGameLock(roomCode, () -> {
			Game before = gameRepository.findByRoomCode(roomCode)
					.orElseThrow(() -> new NotFoundException("No game in this room"));
			if (!before.isInProgress()) {
				throw new ConflictException("Game is not in progress");
			}
			if (!before.hasPlayer(command.actor())) {
				throw new ConflictException("Not a player in this game");
			}
			Game after = before.pass(command.actor(), Instant.now());
			gameRepository.save(after);
			turnTimer.sync(after);
			boolean flushed = before.getCurrentRound().isInProgress() && after.getCurrentRound().isNewRound();
			events.add(GameRealtimeEvent.of(
					flushed ? GameRealtimeEvent.GAME_FLUSHED : GameRealtimeEvent.GAME_PASSED,
					GameSnapshot.from(after),
					command.actor(),
					flushed ? "PASS_CIRCLE" : null));
			appendEndedIfNeeded(events, after);
			return GameView.of(after, command.actor());
		});
		for (GameRealtimeEvent event : events) {
			eventPublisher.publish(event);
		}
		return view;
	}

	@Override
	public GameView challenge(ChallengeCommand command) {
		String roomCode = normalize(command.roomCode());
		List<GameRealtimeEvent> events = new java.util.ArrayList<>();
		GameView view = withGameLock(roomCode, () -> {
			Game before = gameRepository.findByRoomCode(roomCode)
					.orElseThrow(() -> new NotFoundException("No game in this room"));
			if (!before.isInProgress()) {
				throw new ConflictException("Game is not in progress");
			}
			if (!before.hasPlayer(command.actor())) {
				throw new ConflictException("Not a player in this game");
			}
			ChallengeResolution resolution = before.getCurrentRound().challenge(command.actor());
			Game after = before.challenge(command.actor(), Instant.now());
			gameRepository.save(after);
			turnTimer.sync(after);
			var revealedCards = resolution.pile().lastPlay()
					.map(play -> play.cards())
					.orElse(List.of());
			events.add(GameRealtimeEvent.of(
					GameRealtimeEvent.GAME_CHALLENGED,
					GameSnapshot.from(after),
					command.actor(),
					resolution.lastPlayer(),
					resolution.bluffCaught() ? "BLUFF_CAUGHT" : "HONEST",
					revealedCards));
			appendEndedIfNeeded(events, after);
			return GameView.of(after, command.actor());
		});
		for (GameRealtimeEvent event : events) {
			eventPublisher.publish(event);
		}
		return view;
	}

	@Override
	public void handleTurnTimeout(String roomCode, long expectedRevision) {
		String code = normalize(roomCode);
		List<GameRealtimeEvent> events = withGameLock(code, () -> {
			Game before = gameRepository.findByRoomCode(code).orElse(null);
			if (before == null || !before.isInProgress()) {
				turnTimer.cancel(code);
				return List.of();
			}
			if (before.getRevision() != expectedRevision) {
				return List.of();
			}
			boolean wasNewRound = before.getCurrentRound().isNewRound();
			Actor subject = wasNewRound
					? before.getCurrentRound().lead()
					: before.getCurrentRound().currentPlayer();
			Game after = before.handleTimeout(Instant.now(), random);
			if (after == before) {
				turnTimer.sync(before);
				return List.of();
			}
			gameRepository.save(after);
			turnTimer.sync(after);
			boolean flushed = !wasNewRound && after.getCurrentRound().isNewRound();
			String reason = wasNewRound ? "LEAD_TIMEOUT" : (flushed ? "AUTO_PASS_FLUSH" : "AUTO_PASS");
			String type = flushed ? GameRealtimeEvent.GAME_FLUSHED : GameRealtimeEvent.GAME_TURN_TIMEOUT;
			List<GameRealtimeEvent> published = new java.util.ArrayList<>();
			published.add(GameRealtimeEvent.of(type, GameSnapshot.from(after), subject, reason));
			appendEndedIfNeeded(published, after);
			return published;
		});
		for (GameRealtimeEvent event : events) {
			eventPublisher.publish(event);
		}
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
			turnTimer.cancel(roomCode);
			return null;
		});
	}

	private void change(String roomCode, UnaryOperator<Game> mutation, String eventType, Actor subject, String reason) {
		List<GameRealtimeEvent> events = withGameLock(roomCode, () -> {
			Game before = gameRepository.findByRoomCode(roomCode).orElse(null);
			if (before == null || !before.isInProgress()) {
				return List.of();
			}
			boolean wasInProgressRound = before.getCurrentRound().isInProgress();
			Game after = mutation.apply(before);
			if (after == before) {
				return List.of();
			}
			gameRepository.save(after);
			turnTimer.sync(after);
			List<GameRealtimeEvent> published = new java.util.ArrayList<>();
			published.add(GameRealtimeEvent.of(eventType, GameSnapshot.from(after), subject, reason));
			if (wasInProgressRound && after.isInProgress() && after.getCurrentRound().isNewRound()) {
				published.add(GameRealtimeEvent.of(
						GameRealtimeEvent.GAME_FLUSHED,
						GameSnapshot.from(after),
						subject,
						"LEAVE"));
			}
			appendEndedIfNeeded(published, after);
			return published;
		});
		for (GameRealtimeEvent event : events) {
			eventPublisher.publish(event);
		}
	}

	private void appendEndedIfNeeded(List<GameRealtimeEvent> events, Game after) {
		if (after.isInProgress()) {
			return;
		}
		turnTimer.cancel(after.getRoomCode());
		events.add(GameRealtimeEvent.of(GameRealtimeEvent.GAME_ENDED, GameSnapshot.from(after), null, null));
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
		return roomCode.trim().toLowerCase(Locale.ROOT);
	}
}
