package com.palashvishwas.games.spring_bluff.game.domain.model;

import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

import com.palashvishwas.games.spring_bluff.cards.domain.model.Rank;
import com.palashvishwas.games.spring_bluff.game.domain.model.states.round.RoundState;
import com.palashvishwas.games.spring_bluff.game.domain.model.states.round.RoundStates;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

/**
 * Current round: phase in {@link RoundState}, lead, current player, declared rank, pile,
 * who has passed since the last play, and action deadline. Phase policy lives on state.
 */
public final class Round {

	private final RoundState state;
	private final Actor lead;
	private final Actor currentPlayer;
	private final Rank declaredRank;
	private final PlayStack pile;
	/** Actors who passed since the last play; cleared when someone plays. */
	private final Set<Actor> passedSinceLastPlay;
	private final Instant actionDeadlineAt;

	private Round(
			RoundState state,
			Actor lead,
			Actor currentPlayer,
			Rank declaredRank,
			PlayStack pile,
			Set<Actor> passedSinceLastPlay,
			Instant actionDeadlineAt) {
		if (state == null || lead == null || currentPlayer == null || pile == null) {
			throw new ValidationException("Round state, lead, current player and pile are required");
		}
		this.state = state;
		this.lead = lead;
		this.currentPlayer = currentPlayer;
		this.declaredRank = declaredRank;
		this.pile = pile;
		this.passedSinceLastPlay = Set.copyOf(passedSinceLastPlay == null ? Set.of() : passedSinceLastPlay);
		this.actionDeadlineAt = actionDeadlineAt;
	}

	public static Round newRound(Actor lead) {
		return newRound(lead, null);
	}

	public static Round newRound(Actor lead, Instant actionDeadlineAt) {
		return new Round(RoundStates.newRound(), lead, lead, null, PlayStack.empty(), Set.of(), actionDeadlineAt);
	}

	public Round withLead(Actor newLead) {
		return state.withLead(this, newLead);
	}

	public void assertCanPlay(Actor actor, Rank declaredRank) {
		state.assertCanPlay(this, actor, declaredRank);
	}

	/**
	 * Phase-gated play: assert then apply. {@code nextPlayer} is computed by {@link Game} from seats.
	 */
	public Round play(Actor actor, Rank declaredRank, Play play, Actor nextPlayer) {
		state.assertCanPlay(this, actor, declaredRank);
		return state.afterPlay(this, play, declaredRank, nextPlayer);
	}

	public Round afterPlay(Play play, Rank declaredRank, Actor nextPlayer) {
		return state.afterPlay(this, play, declaredRank, nextPlayer);
	}

	/**
	 * Phase-gated pass. May advance the turn or flush when every seated player has passed
	 * since the last play.
	 */
	public Round pass(Actor actor, List<Actor> seatOrder, Duration turnTimeout, Instant now) {
		return state.afterPass(this, actor, seatOrder, turnTimeout, now);
	}

	/**
	 * Challenge the last play. Anyone except the last player; {@code Game} applies pile → hand.
	 */
	public ChallengeResolution challenge(Actor challenger) {
		return state.resolveChallenge(this, challenger);
	}

	public boolean isActionDeadlinePassed(Instant now) {
		return actionDeadlineAt != null && now != null && !now.isBefore(actionDeadlineAt);
	}

	/**
	 * Phase reaction to a fired turn timer. {@code NEW_ROUND}: skip lead; {@code IN_PROGRESS}: auto-pass.
	 */
	public Round handleTimeout(
			List<Actor> onlineInSeatOrder,
			PlayStack leadHistory,
			Duration turnTimeout,
			Instant now,
			Random random) {
		return state.handleTimeout(this, onlineInSeatOrder, leadHistory, turnTimeout, now, random);
	}

	/** Lead / current-player fixup when a seated actor leaves. Current leave = auto-pass. */
	public Round afterPlayerLeft(
			Actor removed,
			List<Actor> seatOrderBeforeRemoval,
			List<Actor> remainingSeatOrder,
			List<Actor> onlineAmongRemaining,
			PlayStack leadHistory,
			Duration turnTimeout,
			Instant now,
			Random random) {
		return state.afterPlayerLeft(
				this,
				removed,
				seatOrderBeforeRemoval,
				remainingSeatOrder,
				onlineAmongRemaining,
				leadHistory,
				turnTimeout,
				now,
				random);
	}

	/**
	 * Next lead among {@code onlineInSeatOrder}, excluding {@code excluded}.
	 * Uses {@code leadHistory} (typically last resolved pile), then seat order, then random.
	 */
	public Actor chooseNextLeadExcluding(
			List<Actor> onlineInSeatOrder,
			Actor excluded,
			PlayStack leadHistory,
			Random random) {
		if (onlineInSeatOrder == null || onlineInSeatOrder.isEmpty()) {
			return null;
		}
		List<Actor> eligible = onlineInSeatOrder.stream()
				.filter(actor -> excluded == null || !actor.equals(excluded))
				.toList();
		if (eligible.isEmpty()) {
			return null;
		}
		return LeadSuccession.choose(leadHistory, onlineInSeatOrder, excluded, eligible, random);
	}

	public Round withCurrentPlayer(Actor next) {
		if (next == null) {
			throw new ValidationException("Current player is required");
		}
		if (next.equals(currentPlayer)) {
			return this;
		}
		return new Round(state, lead, next, declaredRank, pile, passedSinceLastPlay, actionDeadlineAt);
	}

	public Round withCurrentPlayerAndPassed(Actor next, Set<Actor> passed) {
		if (next == null) {
			throw new ValidationException("Current player is required");
		}
		return new Round(state, lead, next, declaredRank, pile, passed, actionDeadlineAt);
	}

	public Round withPassedSinceLastPlay(Set<Actor> passed) {
		return new Round(state, lead, currentPlayer, declaredRank, pile, passed, actionDeadlineAt);
	}

	public Round toInProgress(Rank rank, PlayStack nextPile, Actor nextPlayer) {
		if (rank == null || nextPile == null || nextPlayer == null) {
			throw new ValidationException("Declared rank, pile and next player are required");
		}
		return new Round(RoundStates.inProgress(), lead, nextPlayer, rank, nextPile, Set.of(), null);
	}

	public Round withPileAndCurrent(PlayStack nextPile, Actor nextPlayer) {
		if (nextPile == null || nextPlayer == null) {
			throw new ValidationException("Pile and next player are required");
		}
		// A play resets the pass circle.
		return new Round(state, lead, nextPlayer, declaredRank, nextPile, Set.of(), actionDeadlineAt);
	}

	/** Used by round-state transitions that rebuild a fresh new round. */
	public Round withStateAndLead(RoundState newState, Actor newLead) {
		return new Round(newState, newLead, newLead, null, PlayStack.empty(), Set.of(), actionDeadlineAt);
	}

	public Round withActionDeadline(Instant deadline) {
		return new Round(state, lead, currentPlayer, declaredRank, pile, passedSinceLastPlay, deadline);
	}

	public static Set<Actor> withPasser(Set<Actor> existing, Actor passer) {
		Set<Actor> next = new HashSet<>(existing == null ? Set.of() : existing);
		next.add(passer);
		return Set.copyOf(next);
	}

	public static boolean everyonePassed(Set<Actor> passed, List<Actor> seated) {
		if (seated == null || seated.isEmpty()) {
			return false;
		}
		Set<Actor> have = passed == null ? Set.of() : passed;
		return have.containsAll(seated);
	}

	public RoundStatus status() {
		return state.status();
	}

	public boolean isNewRound() {
		return state.isNewRound();
	}

	public boolean isInProgress() {
		return state.isInProgress();
	}

	public Actor lead() {
		return lead;
	}

	public Actor currentPlayer() {
		return currentPlayer;
	}

	public Rank declaredRank() {
		return declaredRank;
	}

	public PlayStack pile() {
		return pile;
	}

	public Set<Actor> passedSinceLastPlay() {
		return passedSinceLastPlay;
	}

	/** When the current action window ends; {@code null} if no timer. */
	public Instant actionDeadlineAt() {
		return actionDeadlineAt;
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		return other instanceof Round round
				&& state.status() == round.state.status()
				&& lead.equals(round.lead)
				&& currentPlayer.equals(round.currentPlayer)
				&& Objects.equals(declaredRank, round.declaredRank)
				&& pile.plays().equals(round.pile.plays())
				&& passedSinceLastPlay.equals(round.passedSinceLastPlay)
				&& Objects.equals(actionDeadlineAt, round.actionDeadlineAt);
	}

	@Override
	public int hashCode() {
		return Objects.hash(
				state.status(), lead, currentPlayer, declaredRank, pile.plays(), passedSinceLastPlay, actionDeadlineAt);
	}
}
