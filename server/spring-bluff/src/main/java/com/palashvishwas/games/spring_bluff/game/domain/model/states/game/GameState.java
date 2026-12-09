package com.palashvishwas.games.spring_bluff.game.domain.model.states.game;

import com.palashvishwas.games.spring_bluff.game.domain.model.Game;
import com.palashvishwas.games.spring_bluff.game.domain.model.GameStatus;

/**
 * State pattern for game lifecycle ({@code IN_PROGRESS} / {@code FINISHED} / {@code ABORTED}).
 * Transitions return a new {@link Game}.
 */
public interface GameState {

	GameStatus status();

	boolean isInProgress();

	Game finish(Game game);

	Game abort(Game game);
}
