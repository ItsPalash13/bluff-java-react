package com.palashvishwas.games.spring_bluff.game.application.port.in;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;

/** Keeps the game in step with room membership and presence. */
public interface GameMembershipUseCase {

	void playerDisconnected(String roomCode, Actor actor);

	void playerReconnected(String roomCode, Actor actor);

	/** Left, kicked, or grace expired: seat is removed, hand goes out of play. */
	void playerLeft(String roomCode, Actor actor, String reason);

	/** Room is gone: drop its game. */
	void roomClosed(String roomCode);
}
