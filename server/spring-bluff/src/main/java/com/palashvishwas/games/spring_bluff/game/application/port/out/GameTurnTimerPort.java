package com.palashvishwas.games.spring_bluff.game.application.port.out;

import java.time.Instant;

import com.palashvishwas.games.spring_bluff.game.domain.model.Game;

/** Schedules / cancels the per-room action deadline (lead-open / turn). */
public interface GameTurnTimerPort {

	void schedule(String roomCode, long revision, Instant deadlineAt);

	void cancel(String roomCode);

	default void sync(Game game) {
		if (game == null || !game.isInProgress()) {
			if (game != null) {
				cancel(game.getRoomCode());
			}
			return;
		}
		var round = game.getCurrentRound();
		if (round.isNewRound() && round.actionDeadlineAt() != null) {
			schedule(game.getRoomCode(), game.getRevision(), round.actionDeadlineAt());
		} else {
			cancel(game.getRoomCode());
		}
	}
}
