package com.palashvishwas.games.spring_bluff.game.domain.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;

import com.palashvishwas.games.spring_bluff.cards.domain.model.Card;
import com.palashvishwas.games.spring_bluff.cards.domain.model.Deck;
import com.palashvishwas.games.spring_bluff.cards.domain.model.Rank;
import com.palashvishwas.games.spring_bluff.cards.domain.service.DeckDomainService;
import com.palashvishwas.games.spring_bluff.game.domain.model.states.game.GameState;
import com.palashvishwas.games.spring_bluff.game.domain.model.states.game.GameStates;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.ConflictException;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

/**
 * One game in a room. Immutable: every change returns a new {@link Game}.
 * <p>
 * Play slice: lead opens {@code NEW_ROUND} with cards + declared rank; then players
 * place 1–4 cards in seat order under {@code IN_PROGRESS}. Challenge comes later.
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
	private final PlayStack lastResolvedPlays;
	private final long revision;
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
			PlayStack lastResolvedPlays,
			long revision,
			Instant createdAt) {
		this.id = id;
		this.roomId = roomId;
		this.roomCode = roomCode;
		this.state = state;
		this.settings = settings;
		this.players = List.copyOf(players);
		this.outOfPlay = List.copyOf(outOfPlay);
		this.currentRound = currentRound;
		this.lastResolvedPlays = lastResolvedPlays == null ? PlayStack.empty() : lastResolvedPlays;
		this.revision = revision;
		this.createdAt = createdAt;
	}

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
		Instant leadDeadline = now.plus(settings.turnTimeout());

		return new Game(
				null,
				roomId,
				roomCode,
				GameStates.inProgress(),
				settings,
				seated,
				dealt.remaining().cards(),
				Round.newRound(lead, leadDeadline),
				PlayStack.empty(),
				0L,
				now);
	}

	public Game withId(Long newId) {
		return copy(newId, state, players, outOfPlay, currentRound, lastResolvedPlays, revision);
	}

	public Game withState(GameState newState) {
		if (newState == null) {
			throw new ValidationException("Game state is required");
		}
		if (newState == state) {
			return this;
		}
		return copy(id, newState, players, outOfPlay, currentRound, lastResolvedPlays, revision + 1);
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
	 * Places 1–4 cards. Game owns hands / seat order; phase rules live on {@link Round}.
	 */
	public Game play(Actor actor, List<Card> cards, Rank declaredRank, Instant now) {
		if (!isInProgress()) {
			throw new ConflictException("Game is not in progress");
		}
		if (actor == null || now == null) {
			throw new ValidationException("Actor and time are required");
		}
		if (cards == null || cards.size() < Play.MIN_CARDS || cards.size() > Play.MAX_CARDS) {
			throw new ValidationException(
					"Play must contain between " + Play.MIN_CARDS + " and " + Play.MAX_CARDS + " cards");
		}
		Player player = findPlayer(actor).orElseThrow(() -> new ConflictException("Not a player in this game"));
		Hand nextHand = player.hand().without(cards);
		Play play = new Play(actor, cards, now);
		List<Player> nextPlayers = players.stream()
				.map(p -> p.actor().equals(actor) ? p.withHand(nextHand) : p)
				.toList();
		Actor nextPlayer = TurnOrder.nextAfter(nextPlayers, actor);
		Round nextRound = currentRound
				.play(actor, declaredRank, play, nextPlayer)
				.withActionDeadline(now.plus(settings.turnTimeout()));
		return applyRoundChange(nextPlayers, nextRound);
	}

	/**
	 * Pass (IN_PROGRESS only). May flush when everyone else has passed since the last play.
	 */
	public Game pass(Actor actor, Instant now) {
		if (!isInProgress()) {
			throw new ConflictException("Game is not in progress");
		}
		if (actor == null || now == null) {
			throw new ValidationException("Actor and time are required");
		}
		if (!hasPlayer(actor)) {
			throw new ConflictException("Not a player in this game");
		}
		List<Actor> seats = players.stream().map(Player::actor).toList();
		Round nextRound = currentRound.pass(actor, seats, settings.turnTimeout(), now);
		return applyRoundChange(players, nextRound);
	}

	/**
	 * Challenge the last play. Pile goes to the loser of the challenge; winner of the call leads.
	 * Caught bluff → pile to last player, challenger leads; honest → pile to challenger, last player leads.
	 */
	public Game challenge(Actor challenger, Instant now) {
		if (!isInProgress()) {
			throw new ConflictException("Game is not in progress");
		}
		if (challenger == null || now == null) {
			throw new ValidationException("Challenger and time are required");
		}
		if (!hasPlayer(challenger)) {
			throw new ConflictException("Not a player in this game");
		}
		ChallengeResolution resolution = currentRound.challenge(challenger);
		List<Card> pileCards = cardsInPile(resolution.pile());
		List<Player> nextPlayers = players.stream()
				.map(player -> player.actor().equals(resolution.pileReceiver())
						? player.withHand(player.hand().plus(pileCards))
						: player)
				.toList();
		Round nextRound = Round.newRound(resolution.newLead(), now.plus(settings.turnTimeout()));
		return copy(
				id,
				state,
				nextPlayers,
				outOfPlay,
				nextRound,
				resolution.pile(),
				revision + 1);
	}

	/**
	 * Deadline fire. Game only gates match status and supplies roster context;
	 * phase policy lives on {@link Round} (lead skip or auto-pass / flush).
	 */
	public Game handleTimeout(Instant now, Random random) {
		if (!isInProgress()) {
			return this;
		}
		if (now == null) {
			throw new ValidationException("Time is required");
		}
		if (!currentRound.isActionDeadlinePassed(now)) {
			return this;
		}
		if (random == null) {
			throw new ValidationException("Random source is required");
		}
		List<Actor> turnContext = currentRound.isNewRound()
				? onlineActorsInSeatOrder()
				: players.stream().map(Player::actor).toList();
		Round nextRound = currentRound.handleTimeout(
				turnContext,
				lastResolvedPlays,
				settings.turnTimeout(),
				now,
				random);
		if (nextRound == currentRound) {
			return this;
		}
		return applyRoundChange(players, nextRound);
	}

	public Game withCurrentRound(Round nextRound) {
		if (nextRound == null) {
			throw new ValidationException("Round is required");
		}
		if (nextRound == currentRound) {
			return this;
		}
		return applyRoundChange(players, nextRound);
	}

	/**
	 * Currently online (ACTIVE) seated actors in seat order.
	 * Falls back to all seated actors only when nobody is ACTIVE.
	 */
	public List<Actor> onlineActorsInSeatOrder() {
		List<Actor> online = players.stream()
				.filter(player -> player.status() == PlayerStatus.ACTIVE)
				.map(Player::actor)
				.toList();
		if (!online.isEmpty()) {
			return online;
		}
		return players.stream().map(Player::actor).toList();
	}

	/**
	 * Removes the player; hand → out of play. Current-player leave auto-passes; may flush when
	 * every remaining player has already passed. Aborts when fewer than {@link GameSettings#MIN_PLAYERS}.
	 */
	public Game removePlayer(Actor actor, Random random) {
		return removePlayer(actor, Instant.now(), random);
	}

	public Game removePlayer(Actor actor, Instant now, Random random) {
		if (!isInProgress()) {
			return this;
		}
		Optional<Player> found = findPlayer(actor);
		if (found.isEmpty()) {
			return this;
		}
		if (random == null || now == null) {
			throw new ValidationException("Random source and time are required");
		}
		Player removed = found.get();
		List<Player> remaining = players.stream()
				.filter(player -> !player.actor().equals(actor))
				.toList();
		List<Card> dead = new ArrayList<>(outOfPlay);
		dead.addAll(removed.hand().cards());

		if (remaining.size() < GameSettings.MIN_PLAYERS) {
			dead.addAll(cardsInPile(currentRound.pile()));
			Game updated = copy(id, state, remaining, dead, currentRound, lastResolvedPlays, revision + 1);
			return updated.abort();
		}

		List<Actor> beforeSeats = players.stream().map(Player::actor).toList();
		List<Actor> remainingSeats = remaining.stream().map(Player::actor).toList();
		List<Actor> online = remaining.stream()
				.filter(player -> player.status() == PlayerStatus.ACTIVE)
				.map(Player::actor)
				.toList();
		Round previousRound = currentRound;
		Round nextRound = previousRound.afterPlayerLeft(
				actor,
				beforeSeats,
				remainingSeats,
				online,
				lastResolvedPlays,
				settings.turnTimeout(),
				now,
				random);

		PlayStack resolved = lastResolvedPlays;
		if (isFlush(previousRound, nextRound)) {
			dead.addAll(cardsInPile(previousRound.pile()));
			resolved = previousRound.pile();
		}
		return copy(id, state, remaining, dead, nextRound, resolved, revision + 1);
	}

	/**
	 * Applies a new round; if the previous open pile was flushed into {@code NEW_ROUND},
	 * moves those cards to out-of-play and records them as last resolved plays.
	 */
	private Game applyRoundChange(List<Player> nextPlayers, Round nextRound) {
		if (nextRound == currentRound && nextPlayers == players) {
			return this;
		}
		List<Card> dead = outOfPlay;
		PlayStack resolved = lastResolvedPlays;
		if (isFlush(currentRound, nextRound)) {
			dead = new ArrayList<>(outOfPlay);
			dead.addAll(cardsInPile(currentRound.pile()));
			resolved = currentRound.pile();
		}
		return copy(id, state, nextPlayers, dead, nextRound, resolved, revision + 1);
	}

	private static boolean isFlush(Round previous, Round next) {
		return previous != null
				&& next != null
				&& previous.isInProgress()
				&& next.isNewRound()
				&& !previous.pile().isEmpty();
	}

	private static List<Card> cardsInPile(PlayStack pile) {
		if (pile == null || pile.isEmpty()) {
			return List.of();
		}
		List<Card> cards = new ArrayList<>();
		for (Play play : pile.plays()) {
			cards.addAll(play.cards());
		}
		return cards;
	}

	/** Used when a challenge resolves; also handy for tests of lead succession. */
	public Game withLastResolvedPlays(PlayStack plays) {
		PlayStack next = plays == null ? PlayStack.empty() : plays;
		if (next == lastResolvedPlays) {
			return this;
		}
		return copy(id, state, players, outOfPlay, currentRound, next, revision + 1);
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
		return copy(id, state, updated, outOfPlay, currentRound, lastResolvedPlays, revision + 1);
	}

	private Game copy(
			Long newId,
			GameState newState,
			List<Player> newPlayers,
			List<Card> newOutOfPlay,
			Round newRound,
			PlayStack newLastResolved,
			long newRevision) {
		return new Game(
				newId,
				roomId,
				roomCode,
				newState,
				settings,
				newPlayers,
				newOutOfPlay,
				newRound,
				newLastResolved,
				newRevision,
				createdAt);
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

	public PlayStack getLastResolvedPlays() {
		return lastResolvedPlays;
	}

	public long getRevision() {
		return revision;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
