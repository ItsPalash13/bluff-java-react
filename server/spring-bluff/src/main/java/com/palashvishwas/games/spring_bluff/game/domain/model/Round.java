package com.palashvishwas.games.spring_bluff.game.domain.model;

import java.util.Objects;

import com.palashvishwas.games.spring_bluff.game.domain.model.states.round.RoundState;
import com.palashvishwas.games.spring_bluff.game.domain.model.states.round.RoundStates;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

/**
 * Current round. Phase behavior lives in {@link RoundState}
 * (today only {@link RoundStatus#NEW_ROUND}).
 */
public final class Round {

	private final RoundState state;
	private final Actor lead;

	private Round(RoundState state, Actor lead) {
		if (state == null || lead == null) {
			throw new ValidationException("Round status and lead are required");
		}
		this.state = state;
		this.lead = lead;
	}

	public static Round newRound(Actor lead) {
		return new Round(RoundStates.newRound(), lead);
	}

	public static Round restore(RoundStatus status, Actor lead) {
		return new Round(RoundStates.of(status), lead);
	}

	public Round withLead(Actor newLead) {
		return state.withLead(this, newLead);
	}

	/** Used by round-state transitions. */
	public Round withStateAndLead(RoundState newState, Actor newLead) {
		if (newState == null || newLead == null) {
			throw new ValidationException("Round status and lead are required");
		}
		if (newState == state && newLead.equals(lead)) {
			return this;
		}
		return new Round(newState, newLead);
	}

	public RoundStatus status() {
		return state.status();
	}

	public boolean isNewRound() {
		return state.isNewRound();
	}

	public Actor lead() {
		return lead;
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		return other instanceof Round round
				&& state.status() == round.state.status()
				&& lead.equals(round.lead);
	}

	@Override
	public int hashCode() {
		return Objects.hash(state.status(), lead);
	}
}
