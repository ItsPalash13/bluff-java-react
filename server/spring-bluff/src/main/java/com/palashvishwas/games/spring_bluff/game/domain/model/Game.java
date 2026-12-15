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
 * Empty-hand players stay pending until their last play is settled (covered by a later play,
 * flush, or honest challenge). Caught bluffs return the pile and keep them playing.
 * Game ends ({@link GameStatus#FINISHED}) when fewer than {@link GameSettings#MIN_PLAYERS}
 * remain in play.
 */
public final class Game {

	/** Max hand size for the lead same-rank auto-win shortcut. */
	public static final int LEAD_AUTO_WIN_MAX_CARDS = Play.MAX_CARDS;

	private final Long id;
	private final Long roomId;
	private final String roomCode;
	private final GameState state;
	private final GameSettings settings;
	private final List<Player> players;
	private final List<Actor> winners;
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
			List<Actor> winners,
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
		this.winners = List.copyOf(winners == null ? List.of() : winners);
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
					participant.avatarImageId(),
					PlayerStatus.ACTIVE,
					Hand.of(dealt.hands().get(i).cards())));
		}
		Actor lead = seated.get(random.nextInt(playerCount)).actor();
		Instant leadDeadline = now.plus(settings.turnTimeout());

		Game game = new Game(
				null,
				roomId,
				roomCode,
				GameStates.inProgress(),
				settings,
				seated,
				List.of(),
				dealt.remaining().cards(),
				Round.newRound(lead, leadDeadline),
				PlayStack.empty(),
				0L,
				now);
		return game.applyLeadAutoWins(now);
	}

	public Game withId(Long newId) {
		return copy(newId, state, players, winners, outOfPlay, currentRound, lastResolvedPlays, revision);
	}

	public Game withState(GameState newState) {
		if (newState == null) {
			throw new ValidationException("Game state is required");
		}
		if (newState == state) {
			return this;
		}
		return copy(id, newState, players, winners, outOfPlay, currentRound, lastResolvedPlays, revision + 1);
	}

	public Game finish() {
		return state.finish(this);
	}

	/**
	 * Ends the game: any seats still in play are appended to {@link #getWinners()} (typically
	 * the last remaining player), then status becomes {@link GameStatus#FINISHED}.
	 */
	public Game finishWithRemainingWinners() {
		if (!isInProgress()) {
			return this;
		}
		List<Actor> remaining = playingActors();
		List<Player> nextPlayers = players;
		List<Actor> nextWinners = winners;
		for (Actor actor : remaining) {
			nextPlayers = markOut(nextPlayers, actor);
			nextWinners = appendWinner(nextWinners, actor);
		}
		Game updated = this;
		if (nextPlayers != players || !nextWinners.equals(winners)) {
			updated = copy(
					id,
					state,
					nextPlayers,
					nextWinners,
					outOfPlay,
					currentRound,
					lastResolvedPlays,
					revision + 1);
		}
		return updated.finish();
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
	 * Places 1–4 cards. Covering a pending empty last play promotes that player to winners.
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
		if (!isStillPlaying(player)) {
			throw new ConflictException("Player is out of the game");
		}
		Hand nextHand = player.hand().without(cards);
		Play play = new Play(actor, cards, now);

		List<Player> nextPlayers = players.stream()
				.map(p -> p.actor().equals(actor) ? p.withHand(nextHand) : p)
				.toList();
		List<Actor> nextWinners = winners;

		Actor covered = pendingEmptyActor();
		if (covered != null && !covered.equals(actor)) {
			nextPlayers = markOut(nextPlayers, covered);
			nextWinners = appendWinner(nextWinners, covered);
		}

		List<Player> turnPool = stillPlaying(nextPlayers);
		Actor nextPlayer = TurnOrder.nextAfter(turnPool, actor);
		Round nextRound = currentRound
				.play(actor, declaredRank, play, nextPlayer)
				.withActionDeadline(now.plus(settings.turnTimeout()));
		return settleAfterRoundChange(nextPlayers, nextWinners, nextRound, now);
	}

	/**
	 * Pass (IN_PROGRESS only). Does not promote a pending empty player — their play stays
	 * challengeable while it remains top of the pile. May flush when everyone still playing
	 * has passed since the last play.
	 */
	public Game pass(Actor actor, Instant now) {
		if (!isInProgress()) {
			throw new ConflictException("Game is not in progress");
		}
		if (actor == null || now == null) {
			throw new ValidationException("Actor and time are required");
		}
		Player player = findPlayer(actor).orElseThrow(() -> new ConflictException("Not a player in this game"));
		if (!isStillPlaying(player)) {
			throw new ConflictException("Player is out of the game");
		}
		List<Actor> seats = playingActors();
		Round nextRound = currentRound.pass(actor, seats, settings.turnTimeout(), now);
		return settleAfterRoundChange(players, winners, nextRound, now);
	}

	/**
	 * Challenge the last play. Caught bluff → pile to last player (pending empty cleared by
	 * cards). Honest → pile to challenger; empty last player becomes a winner.
	 */
	public Game challenge(Actor challenger, Instant now) {
		if (!isInProgress()) {
			throw new ConflictException("Game is not in progress");
		}
		if (challenger == null || now == null) {
			throw new ValidationException("Challenger and time are required");
		}
		Player challengerPlayer = findPlayer(challenger)
				.orElseThrow(() -> new ConflictException("Not a player in this game"));
		if (!isStillPlaying(challengerPlayer)) {
			throw new ConflictException("Player is out of the game");
		}
		ChallengeResolution resolution = currentRound.challenge(challenger);
		List<Card> pileCards = cardsInPile(resolution.pile());

		List<Player> nextPlayers = players.stream()
				.map(player -> player.actor().equals(resolution.pileReceiver())
						? player.withHand(player.hand().plus(pileCards))
						: player)
				.toList();
		List<Actor> nextWinners = winners;
		Actor newLead = resolution.newLead();

		if (!resolution.bluffCaught()) {
			Actor last = resolution.lastPlayer();
			Optional<Player> lastSeat = nextPlayers.stream()
					.filter(p -> p.actor().equals(last))
					.findFirst();
			if (lastSeat.isPresent() && lastSeat.get().hand().isEmpty() && isStillPlaying(lastSeat.get())) {
				nextPlayers = markOut(nextPlayers, last);
				nextWinners = appendWinner(nextWinners, last);
				if (last.equals(newLead)) {
					newLead = nextPlayingAfter(nextPlayers, last).orElse(null);
				}
			}
		}

		List<Player> seatedAfterChallenge = nextPlayers;
		Actor leadAfterChallenge = newLead;
		if (leadAfterChallenge == null || !isPlayingActor(seatedAfterChallenge, leadAfterChallenge)) {
			leadAfterChallenge = nextPlayingAfter(seatedAfterChallenge, resolution.challenger())
					.orElseGet(() -> firstPlaying(seatedAfterChallenge).orElse(resolution.challenger()));
		}

		Round nextRound = Round.newRound(leadAfterChallenge, now.plus(settings.turnTimeout()));
		Game updated = copy(
				id,
				state,
				seatedAfterChallenge,
				nextWinners,
				outOfPlay,
				nextRound,
				resolution.pile(),
				revision + 1);
		return updated.applyLeadAutoWins(now).finishIfTooFewPlaying();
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
				? onlinePlayingActorsInSeatOrder()
				: playingActors();
		Round nextRound = currentRound.handleTimeout(
				turnContext,
				lastResolvedPlays,
				settings.turnTimeout(),
				now,
				random);
		if (nextRound == currentRound) {
			return this;
		}
		return settleAfterRoundChange(players, winners, nextRound, now);
	}

	public Game withCurrentRound(Round nextRound) {
		if (nextRound == null) {
			throw new ValidationException("Round is required");
		}
		if (nextRound == currentRound) {
			return this;
		}
		return settleAfterRoundChange(players, winners, nextRound, Instant.now());
	}

	/**
	 * Currently online (ACTIVE) seated actors still in play, in seat order.
	 * Falls back to all still-playing actors only when nobody is ACTIVE.
	 */
	public List<Actor> onlineActorsInSeatOrder() {
		return onlinePlayingActorsInSeatOrder();
	}

	private List<Actor> onlinePlayingActorsInSeatOrder() {
		List<Actor> online = players.stream()
				.filter(Game::isStillPlaying)
				.filter(player -> player.status() == PlayerStatus.ACTIVE)
				.map(Player::actor)
				.toList();
		if (!online.isEmpty()) {
			return online;
		}
		return playingActors();
	}

	/**
	 * Removes the player; hand → out of play. Current-player leave auto-passes; may flush when
	 * every remaining player has already passed. Ends the game when fewer than
	 * {@link GameSettings#MIN_PLAYERS} remain in play.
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
		List<Actor> nextWinners = winners.stream().filter(w -> !w.equals(actor)).toList();
		List<Card> dead = new ArrayList<>(outOfPlay);
		dead.addAll(removed.hand().cards());

		long stillIn = remaining.stream().filter(Game::isStillPlaying).count();
		if (stillIn < GameSettings.MIN_PLAYERS) {
			dead.addAll(cardsInPile(currentRound.pile()));
			Game updated = copy(id, state, remaining, nextWinners, dead, currentRound, lastResolvedPlays, revision + 1);
			return updated.finishWithRemainingWinners();
		}

		List<Actor> beforeSeats = playingActors();
		List<Actor> remainingSeats = remaining.stream()
				.filter(Game::isStillPlaying)
				.map(Player::actor)
				.toList();
		List<Actor> online = remaining.stream()
				.filter(Game::isStillPlaying)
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
		Game updated = copy(id, state, remaining, nextWinners, dead, nextRound, resolved, revision + 1);
		if (isFlush(previousRound, nextRound)) {
			updated = updated.promotePendingEmptyFrom(previousRound);
			updated = updated.reseatLeadIfOut(now);
		}
		return updated.applyLeadAutoWins(now).finishIfTooFewPlaying().autoPassIfCurrentHandEmpty(now);
	}

	/**
	 * Applies a new round; if the previous open pile was flushed into {@code NEW_ROUND},
	 * moves those cards to out-of-play, promotes a pending empty last player, and records
	 * last resolved plays.
	 */
	private Game settleAfterRoundChange(
			List<Player> nextPlayers,
			List<Actor> nextWinners,
			Round nextRound,
			Instant now) {
		if (nextRound == currentRound && nextPlayers == players && nextWinners.equals(winners)) {
			return this;
		}
		List<Card> dead = outOfPlay;
		PlayStack resolved = lastResolvedPlays;
		boolean flushed = isFlush(currentRound, nextRound);
		if (flushed) {
			dead = new ArrayList<>(outOfPlay);
			dead.addAll(cardsInPile(currentRound.pile()));
			resolved = currentRound.pile();
		}
		Game updated = copy(id, state, nextPlayers, nextWinners, dead, nextRound, resolved, revision + 1);
		if (flushed) {
			updated = updated.promotePendingEmptyFrom(currentRound);
			updated = updated.reseatLeadIfOut(now);
		}
		return updated.applyLeadAutoWins(now).finishIfTooFewPlaying().autoPassIfCurrentHandEmpty(now);
	}

	/**
	 * Pending-empty seats still rotate for the pass circle; when their turn arrives with no
	 * cards, pass automatically (does not promote — pile stays challengeable until flush/cover).
	 */
	private Game autoPassIfCurrentHandEmpty(Instant now) {
		if (!isInProgress() || !currentRound.isInProgress() || now == null) {
			return this;
		}
		Actor current = currentRound.currentPlayer();
		Optional<Player> seat = findPlayer(current);
		if (seat.isEmpty() || !isStillPlaying(seat.get()) || !seat.get().hand().isEmpty()) {
			return this;
		}
		Round nextRound = currentRound.pass(current, playingActors(), settings.turnTimeout(), now);
		return settleAfterRoundChange(players, winners, nextRound, now);
	}

	/** Promote last play actor if they still have an empty hand and are in play. */
	private Game promotePendingEmptyFrom(Round openRound) {
		Actor pending = openRound.pile().lastPlay().map(Play::actor).orElse(null);
		if (pending == null) {
			return this;
		}
		Optional<Player> seat = findPlayer(pending);
		if (seat.isEmpty() || !isStillPlaying(seat.get()) || !seat.get().hand().isEmpty()) {
			return this;
		}
		return copy(
				id,
				state,
				markOut(players, pending),
				appendWinner(winners, pending),
				outOfPlay,
				currentRound,
				lastResolvedPlays,
				revision + 1);
	}

	private Game reseatLeadIfOut(Instant now) {
		Actor lead = currentRound.lead();
		if (isPlayingActor(players, lead)) {
			return this;
		}
		Optional<Actor> next = nextPlayingAfter(players, lead);
		if (next.isEmpty()) {
			return this;
		}
		Instant deadline = currentRound.actionDeadlineAt() != null
				? currentRound.actionDeadlineAt()
				: now.plus(settings.turnTimeout());
		return copy(
				id,
				state,
				players,
				winners,
				outOfPlay,
				Round.newRound(next.get(), deadline),
				lastResolvedPlays,
				revision + 1);
	}

	/**
	 * While NEW_ROUND lead holds 1–{@link #LEAD_AUTO_WIN_MAX_CARDS} cards of one rank,
	 * promote them and advance the lead (or end the game).
	 */
	private Game applyLeadAutoWins(Instant now) {
		Game current = this;
		while (current.isInProgress() && current.currentRound.isNewRound()) {
			Actor lead = current.currentRound.lead();
			Optional<Player> seat = current.findPlayer(lead);
			if (seat.isEmpty() || !isStillPlaying(seat.get())) {
				Game reseated = current.reseatLeadIfOut(now);
				if (reseated == current) {
					break;
				}
				current = reseated;
				continue;
			}
			Hand hand = seat.get().hand();
			// Empty lead should not hold NEW_ROUND (pending empty must settle first).
			if (hand.isEmpty()) {
				Game promoted = copy(
						current.id,
						current.state,
						markOut(current.players, lead),
						appendWinner(current.winners, lead),
						current.outOfPlay,
						current.currentRound,
						current.lastResolvedPlays,
						current.revision + 1);
				if (promoted.playingActors().size() < GameSettings.MIN_PLAYERS) {
					return promoted.finishWithRemainingWinners();
				}
				current = promoted.reseatLeadIfOut(now);
				continue;
			}
			if (!hand.isUniformRankAtMost(LEAD_AUTO_WIN_MAX_CARDS)) {
				break;
			}
			List<Player> nextPlayers = markOut(current.players, lead);
			List<Actor> nextWinners = appendWinner(current.winners, lead);
			long playing = nextPlayers.stream().filter(Game::isStillPlaying).count();
			if (playing < GameSettings.MIN_PLAYERS) {
				return copy(
						current.id,
						current.state,
						nextPlayers,
						nextWinners,
						current.outOfPlay,
						current.currentRound,
						current.lastResolvedPlays,
						current.revision + 1).finishWithRemainingWinners();
			}
			Actor nextLead = nextPlayingAfter(nextPlayers, lead)
					.orElseThrow(() -> new ConflictException("No lead after auto-win"));
			Instant deadline = now.plus(current.settings.turnTimeout());
			current = copy(
					current.id,
					current.state,
					nextPlayers,
					nextWinners,
					current.outOfPlay,
					Round.newRound(nextLead, deadline),
					current.lastResolvedPlays,
					current.revision + 1);
		}
		return current;
	}

	private Game finishIfTooFewPlaying() {
		if (!isInProgress()) {
			return this;
		}
		if (playingActors().size() < GameSettings.MIN_PLAYERS) {
			return finishWithRemainingWinners();
		}
		return this;
	}

	/** Last play actor with an empty hand who is still in play (pending confirmation). */
	public Actor pendingEmptyActor() {
		return currentRound.pile().lastPlay()
				.map(Play::actor)
				.filter(actor -> findPlayer(actor)
						.filter(Game::isStillPlaying)
						.filter(p -> p.hand().isEmpty())
						.isPresent())
				.orElse(null);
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

	private static List<Player> markOut(List<Player> roster, Actor actor) {
		return roster.stream()
				.map(player -> player.actor().equals(actor)
						? player.withStatus(PlayerStatus.OUT)
						: player)
				.toList();
	}

	private static List<Actor> appendWinner(List<Actor> existing, Actor actor) {
		if (existing.contains(actor)) {
			return existing;
		}
		List<Actor> next = new ArrayList<>(existing);
		next.add(actor);
		return List.copyOf(next);
	}

	private static boolean isStillPlaying(Player player) {
		return player.status() != PlayerStatus.OUT;
	}

	private static boolean isPlayingActor(List<Player> roster, Actor actor) {
		return roster.stream()
				.anyMatch(player -> player.actor().equals(actor) && isStillPlaying(player));
	}

	private static List<Player> stillPlaying(List<Player> roster) {
		return roster.stream().filter(Game::isStillPlaying).toList();
	}

	private static Optional<Actor> firstPlaying(List<Player> roster) {
		return roster.stream().filter(Game::isStillPlaying).map(Player::actor).findFirst();
	}

	private static Optional<Actor> nextPlayingAfter(List<Player> roster, Actor after) {
		List<Actor> seats = roster.stream().map(Player::actor).toList();
		List<Actor> eligible = stillPlaying(roster).stream().map(Player::actor).toList();
		if (eligible.isEmpty()) {
			return Optional.empty();
		}
		Actor next = LeadSuccession.nextEligibleSeat(seats, after, eligible);
		return Optional.ofNullable(next != null ? next : eligible.get(0));
	}

	/** Used when a challenge resolves; also handy for tests of lead succession. */
	public Game withLastResolvedPlays(PlayStack plays) {
		PlayStack next = plays == null ? PlayStack.empty() : plays;
		if (next == lastResolvedPlays) {
			return this;
		}
		return copy(id, state, players, winners, outOfPlay, currentRound, next, revision + 1);
	}

	/** Test / setup helper: replace one seat's hand without advancing the round. */
	public Game withPlayerHand(Actor actor, List<Card> cards) {
		if (actor == null || cards == null) {
			throw new ValidationException("Actor and cards are required");
		}
		if (!hasPlayer(actor)) {
			throw new ConflictException("Not a player in this game");
		}
		Hand hand = Hand.of(cards);
		List<Player> nextPlayers = players.stream()
				.map(player -> player.actor().equals(actor) ? player.withHand(hand) : player)
				.toList();
		return copy(id, state, nextPlayers, winners, outOfPlay, currentRound, lastResolvedPlays, revision + 1);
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

	public List<Actor> playingActors() {
		return players.stream().filter(Game::isStillPlaying).map(Player::actor).toList();
	}

	private Game withPlayerStatus(Actor actor, PlayerStatus newStatus) {
		if (!isInProgress()) {
			return this;
		}
		Optional<Player> found = findPlayer(actor);
		if (found.isEmpty() || found.get().status() == PlayerStatus.OUT || found.get().status() == newStatus) {
			return this;
		}
		List<Player> updated = players.stream()
				.map(player -> player.actor().equals(actor) ? player.withStatus(newStatus) : player)
				.toList();
		return copy(id, state, updated, winners, outOfPlay, currentRound, lastResolvedPlays, revision + 1);
	}

	private Game copy(
			Long newId,
			GameState newState,
			List<Player> newPlayers,
			List<Actor> newWinners,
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
				newWinners,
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

	/** Confirmed finish order (earliest winner first). */
	public List<Actor> getWinners() {
		return winners;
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
