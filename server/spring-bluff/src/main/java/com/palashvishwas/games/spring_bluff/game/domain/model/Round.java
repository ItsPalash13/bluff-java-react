package com.palashvishwas.games.spring_bluff.game.domain.model;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Random;

import com.palashvishwas.games.spring_bluff.cards.domain.model.Rank;
import com.palashvishwas.games.spring_bluff.game.domain.model.states.round.RoundState;
import com.palashvishwas.games.spring_bluff.game.domain.model.states.round.RoundStates;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

/**
 * Current round: phase in {@link RoundState}, lead, current player, declared rank, pile,
 * and action deadline (server clock). Phase policy (play / timeout / leave) lives on state.
 */
public final class Round {

	private final RoundState state;
	private final Actor lead;
	private final Actor currentPlayer;
	private final Rank declaredRank;
	private final PlayStack pile;
	private final Instant actionDeadlineAt;

	private Round(
			RoundState state,
			Actor lead,
			Actor currentPlayer,
			Rank declaredRank,
			PlayStack pile,
			Instant actionDeadlineAt) {
		if (state == null || lead == null || currentPlayer == null || pile == null) {
			throw new ValidationException("Round state, lead, current player and pile are required");
		}
		this.state = state;
		this.lead = lead;
		this.currentPlayer = currentPlayer;
		this.declaredRank = declaredRank;
		this.pile = pile;
		this.actionDeadlineAt = actionDeadlineAt;
	}

	public static Round newRound(Actor lead) {
		return newRound(lead, null);
	}

	public static Round newRound(Actor lead, Instant actionDeadlineAt) {
		return new Round(RoundStates.newRound(), lead, lead, null, PlayStack.empty(), actionDeadlineAt);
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

	public boolean isActionDeadlinePassed(Instant now) {
		return actionDeadlineAt != null && now != null && !now.isBefore(actionDeadlineAt);
	}

	/**
	 * Phase reaction to a fired turn timer. Returns a new round (or {@code this} if no-op).
	 */
	public Round handleTimeout(
			List<Actor> onlineInSeatOrder,
			PlayStack leadHistory,
			Duration turnTimeout,
			Instant now,
			Random random) {
		return state.handleTimeout(this, onlineInSeatOrder, leadHistory, turnTimeout, now, random);
	}

	/** Lead / current-player fixup when a seated actor leaves. */
	public Round afterPlayerLeft(
			Actor removed,
			List<Actor> seatOrderBeforeRemoval,
			List<Actor> remainingSeatOrder,
			List<Actor> onlineAmongRemaining,
			PlayStack leadHistory,
			Random random) {
		return state.afterPlayerLeft(
				this,
				removed,
				seatOrderBeforeRemoval,
				remainingSeatOrder,
				onlineAmongRemaining,
				leadHistory,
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
		return new Round(state, lead, next, declaredRank, pile, actionDeadlineAt);
	}

	public Round toInProgress(Rank rank, PlayStack nextPile, Actor nextPlayer) {
		if (rank == null || nextPile == null || nextPlayer == null) {
			throw new ValidationException("Declared rank, pile and next player are required");
		}
		return new Round(RoundStates.inProgress(), lead, nextPlayer, rank, nextPile, null);
	}

	public Round withPileAndCurrent(PlayStack nextPile, Actor nextPlayer) {
		if (nextPile == null || nextPlayer == null) {
			throw new ValidationException("Pile and next player are required");
		}
		return new Round(state, lead, nextPlayer, declaredRank, nextPile, actionDeadlineAt);
	}

	/** Used by round-state transitions that rebuild a fresh new round. */
	public Round withStateAndLead(RoundState newState, Actor newLead) {
		return new Round(newState, newLead, newLead, null, PlayStack.empty(), actionDeadlineAt);
	}

	public Round withActionDeadline(Instant deadline) {
		return new Round(state, lead, currentPlayer, declaredRank, pile, deadline);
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

	/** When the current action window ends; {@code null} if no timer (e.g. mid-round v1). */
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
				&& Objects.equals(actionDeadlineAt, round.actionDeadlineAt);
	}

	@Override
	public int hashCode() {
		return Objects.hash(state.status(), lead, currentPlayer, declaredRank, pile.plays(), actionDeadlineAt);
	}
}
