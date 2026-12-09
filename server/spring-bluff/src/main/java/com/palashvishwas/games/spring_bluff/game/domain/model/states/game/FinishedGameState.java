package com.palashvishwas.games.spring_bluff.game.domain.model.states.game;

import com.palashvishwas.games.spring_bluff.game.domain.model.Game;
import com.palashvishwas.games.spring_bluff.game.domain.model.GameStatus;

final class FinishedGameState implements GameState {

	static final FinishedGameState INSTANCE = new FinishedGameState();

	private FinishedGameState() {
	}

	@Override
	public GameStatus status() {
		return GameStatus.FINISHED;
	}

	@Override
	public boolean isInProgress() {
		return false;
	}

	@Override
	public Game finish(Game game) {
		return game;
	}

	@Override
	public Game abort(Game game) {
		return game;
	}
}
