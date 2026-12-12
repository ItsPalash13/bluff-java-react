package com.palashvishwas.games.spring_bluff.game.domain.model.states.round;

import com.palashvishwas.games.spring_bluff.game.domain.model.RoundStatus;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

/** Maps persisted {@link RoundStatus} ↔ state objects. */
public final class RoundStates {

	private RoundStates() {
	}

	public static RoundState newRound() {
		return NewRoundState.INSTANCE;
	}

	public static RoundState inProgress() {
		return InProgressRoundState.INSTANCE;
	}

	public static RoundState of(RoundStatus status) {
		if (status == null) {
			throw new ValidationException("Round status is required");
		}
		return switch (status) {
			case NEW_ROUND -> NewRoundState.INSTANCE;
			case IN_PROGRESS -> InProgressRoundState.INSTANCE;
		};
	}
}
