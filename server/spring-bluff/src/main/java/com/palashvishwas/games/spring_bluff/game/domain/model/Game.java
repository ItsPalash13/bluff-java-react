package com.palashvishwas.games.spring_bluff.game.domain.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;

import com.palashvishwas.games.spring_bluff.cards.domain.model.Card;
import com.palashvishwas.games.spring_bluff.cards.domain.model.Deck;
import com.palashvishwas.games.spring_bluff.cards.domain.service.DeckDomainService;
import com.palashvishwas.games.spring_bluff.game.domain.model.states.game.GameState;
import com.palashvishwas.games.spring_bluff.game.domain.model.states.game.GameStates;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

/**
 * One game in a room. Immutable: every change returns a new {@link Game}
 * (or {@code this} when nothing changed).
 * <p>
 * Lifecycle behavior lives in {@link GameState}. Scope today: start (shuffle, deal, random lead)
 * and player presence/removal. Cards that leave play collect in {@link #getOutOfPlay()}.
 */
public final class Game {

	private final Long id;
	private final Long roomId;
	private final String roomCode;
	private final GameState state;
	private final GameSettings settings;
	private final List<Player> players;
	private final List<Card> outOfPlay;
	private final Round currentRound;
	private final Instant createdAt;

	private Game(
			Long id,
			Long roomId,
			String roomCode,
			GameState state,
			GameSettings settings,
			List<Player> players,
			List<Card> outOfPlay,
			Round currentRound,
			Instant createdAt) {
		this.id = id;
		this.roomId = roomId;
		this.roomCode = roomCode;
		this.state = state;
		this.settings = settings;
		this.players = List.copyOf(players);
		this.outOfPlay = List.copyOf(outOfPlay);
		this.currentRound = currentRound;
		this.createdAt = createdAt;
	}

	/**
	 * Shuffles one 52-card deck, deals {@code settings.cardsPerPlayer()} to each participant
	 * (round-robin), keeps the rest out of play, and picks a random lead.
	 */
	public static Game start(
			Long roomId,
			String roomCode,
			GameSettings settings,
			List<GameParticipant> participants,
			DeckDomainService deckService,
			Random random,
			Instant now) {
		if (roomId == null || roomCode == null || roomCode.isBlank()) {
			throw new ValidationException("Room is required");
		}
		if (settings == null || participants == null || deckService == null || random == null || now == null) {
			throw new ValidationException("Settings, participants, deck service, random and time are required");
		}
		int playerCount = participants.size();
		settings.requireValidFor(playerCount);
		long distinct = participants.stream().map(GameParticipant::actor).distinct().count();
		if (distinct != playerCount) {
			throw new ValidationException("A player cannot be seated twice");
		}

		Deck shuffled = deckService.shuffle(Deck.standard52(), random);
		DeckDomainService.DealResult dealt = deckService.deal(shuffled, playerCount, settings.cardsPerPlayer());

		List<Player> seated = new ArrayList<>(playerCount);
		for (int i = 0; i < playerCount; i++) {
			GameParticipant participant = participants.get(i);
			seated.add(new Player(
					participant.actor(),
					participant.displayName(),
					PlayerStatus.ACTIVE,
					Hand.of(dealt.hands().get(i).cards())));
		}
		Actor lead = seated.get(random.nextInt(playerCount)).actor();

		return new Game(
				null,
				roomId,
				roomCode,
				GameStates.inProgress(),
				settings,
				seated,
				dealt.remaining().cards(),
				Round.newRound(lead),
				now);
	}

	public Game withId(Long newId) {
		return new Game(newId, roomId, roomCode, state, settings, players, outOfPlay, currentRound, createdAt);
	}

	/** Used by game-state transitions. */
	public Game withState(GameState newState) {
		if (newState == null) {
			throw new ValidationException("Game state is required");
		}
		if (newState == state) {
			return this;
		}
		return new Game(id, roomId, roomCode, newState, settings, players, outOfPlay, currentRound, createdAt);
	}

	public Game finish() {
		return state.finish(this);
	}

	public Game abort() {
		return state.abort(this);
	}

	public Game markDisconnected(Actor actor) {
		return withPlayerStatus(actor, PlayerStatus.DISCONNECTED);
	}

	public Game markConnected(Actor actor) {
		return withPlayerStatus(actor, PlayerStatus.ACTIVE);
	}

	/**
	 * Removes the player; their hand goes out of play. Fewer than {@link GameSettings#MIN_PLAYERS}
	 * left aborts the game. If the lead leaves a new round, a new lead is drawn at random.
	 */
	public Game removePlayer(Actor actor, Random random) {
		if (!isInProgress()) {
			return this;
		}
		Optional<Player> found = findPlayer(actor);
		if (found.isEmpty()) {
			return this;
		}
		if (random == null) {
			throw new ValidationException("Random source is required");
		}
		Player removed = found.get();
		List<Player> remaining = players.stream()
				.filter(player -> !player.actor().equals(actor))
				.toList();
		List<Card> dead = new ArrayList<>(outOfPlay);
		dead.addAll(removed.hand().cards());

		Round nextRound = currentRound;
		if (remaining.size() >= GameSettings.MIN_PLAYERS
				&& currentRound.isNewRound()
				&& currentRound.lead().equals(actor)) {
			nextRound = currentRound.withLead(remaining.get(random.nextInt(remaining.size())).actor());
		}

		Game updated = new Game(id, roomId, roomCode, state, settings, remaining, dead, nextRound, createdAt);
		if (remaining.size() < GameSettings.MIN_PLAYERS) {
			return updated.abort();
		}
		return updated;
	}

	public Optional<Player> findPlayer(Actor actor) {
		return players.stream().filter(player -> player.actor().equals(actor)).findFirst();
	}

	public boolean hasPlayer(Actor actor) {
		return findPlayer(actor).isPresent();
	}

	public boolean isInProgress() {
		return state.isInProgress();
	}

	private Game withPlayerStatus(Actor actor, PlayerStatus newStatus) {
		if (!isInProgress()) {
			return this;
		}
		Optional<Player> found = findPlayer(actor);
		if (found.isEmpty() || found.get().status() == newStatus) {
			return this;
		}
		List<Player> updated = players.stream()
				.map(player -> player.actor().equals(actor) ? player.withStatus(newStatus) : player)
				.toList();
		return new Game(id, roomId, roomCode, state, settings, updated, outOfPlay, currentRound, createdAt);
	}

	public Long getId() {
		return id;
	}

	public Long getRoomId() {
		return roomId;
	}

	public String getRoomCode() {
		return roomCode;
	}

	public GameStatus getStatus() {
		return state.status();
	}

	public GameSettings getSettings() {
		return settings;
	}

	public List<Player> getPlayers() {
		return players;
	}

	public List<Card> getOutOfPlay() {
		return outOfPlay;
	}

	public Round getCurrentRound() {
		return currentRound;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
