package com.palashvishwas.games.spring_bluff.game.adapter.in.web.response;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;

public record ActorResponse(String actorType, String actorId) {

	public static ActorResponse from(Actor actor) {
		return actor == null ? null : new ActorResponse(actor.type().name(), actor.id());
	}
}
