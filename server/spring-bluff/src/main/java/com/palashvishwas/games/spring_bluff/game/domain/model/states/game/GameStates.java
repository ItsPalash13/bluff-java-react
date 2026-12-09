package com.palashvishwas.games.spring_bluff.game.domain.model.states.game;

import com.palashvishwas.games.spring_bluff.game.domain.model.GameStatus;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

/** Maps persisted {@link GameStatus} ↔ state objects. */
public final class GameStates {

	private GameStates() {
	}

	public static GameState inProgress() {
		return InProgressGameState.INSTANCE;
	}

	public static GameState finished() {
		return FinishedGameState.INSTANCE;
	}

	public static GameState aborted() {
		return AbortedGameState.INSTANCE;
	}

	public static GameState of(GameStatus status) {
		if (status == null) {
			throw new ValidationException("Game status is required");
		}
		return switch (status) {
			case IN_PROGRESS -> InProgressGameState.INSTANCE;
			case FINISHED -> FinishedGameState.INSTANCE;
			case ABORTED -> AbortedGameState.INSTANCE;
		};
	}
}
