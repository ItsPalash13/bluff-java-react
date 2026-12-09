package com.palashvishwas.games.spring_bluff.game.domain.model.states.game;

import com.palashvishwas.games.spring_bluff.game.domain.model.Game;
import com.palashvishwas.games.spring_bluff.game.domain.model.GameStatus;

final class InProgressGameState implements GameState {

	static final InProgressGameState INSTANCE = new InProgressGameState();

	private InProgressGameState() {
	}

	@Override
	public GameStatus status() {
		return GameStatus.IN_PROGRESS;
	}

	@Override
	public boolean isInProgress() {
		return true;
	}

	@Override
	public Game finish(Game game) {
		return game.withState(FinishedGameState.INSTANCE);
	}

	@Override
	public Game abort(Game game) {
		return game.withState(AbortedGameState.INSTANCE);
	}
}
