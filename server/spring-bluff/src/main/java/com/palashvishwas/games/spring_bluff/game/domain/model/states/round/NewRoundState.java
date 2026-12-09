package com.palashvishwas.games.spring_bluff.game.domain.model.states.round;

import com.palashvishwas.games.spring_bluff.game.domain.model.Round;
import com.palashvishwas.games.spring_bluff.game.domain.model.RoundStatus;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

final class NewRoundState implements RoundState {

	static final NewRoundState INSTANCE = new NewRoundState();

	private NewRoundState() {
	}

	@Override
	public RoundStatus status() {
		return RoundStatus.NEW_ROUND;
	}

	@Override
	public boolean isNewRound() {
		return true;
	}

	@Override
	public Round withLead(Round round, Actor newLead) {
		if (newLead == null) {
			throw new ValidationException("Lead is required");
		}
		if (newLead.equals(round.lead())) {
			return round;
		}
		return round.withStateAndLead(this, newLead);
	}
}
