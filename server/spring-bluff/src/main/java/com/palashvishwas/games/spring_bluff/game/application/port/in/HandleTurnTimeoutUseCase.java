package com.palashvishwas.games.spring_bluff.game.application.port.in;

/**
 * Server timer callback: advance the game when an action deadline fires.
 * {@code expectedRevision} guards against stale schedules after intervening moves.
 */
public interface HandleTurnTimeoutUseCase {

	void handleTurnTimeout(String roomCode, long expectedRevision);
}
