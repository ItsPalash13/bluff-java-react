package com.palashvishwas.games.spring_bluff.game.application.port.in;

import com.palashvishwas.games.spring_bluff.game.application.result.GameView;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;

public interface GetGameUseCase {

	/** The game as seen by {@code actor}: public state plus their own hand (if seated). */
	GameView getForMember(String roomCode, Actor actor);
}
