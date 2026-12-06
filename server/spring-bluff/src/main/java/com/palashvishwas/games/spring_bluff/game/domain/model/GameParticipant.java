package com.palashvishwas.games.spring_bluff.game.domain.model;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

/** Someone who will be seated when the game starts. */
public record GameParticipant(Actor actor, String displayName) {

	public GameParticipant {
		if (actor == null) {
			throw new ValidationException("Participant actor is required");
		}
	}
}
