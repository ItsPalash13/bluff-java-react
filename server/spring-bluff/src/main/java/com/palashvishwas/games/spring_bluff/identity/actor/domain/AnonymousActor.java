package com.palashvishwas.games.spring_bluff.identity.actor.domain;

import java.util.UUID;

import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

/**
 * Visitor with no User account. Id is server-issued and session-stable.
 */
public record AnonymousActor(String anonymousId) implements Actor {

	public AnonymousActor {
		if (anonymousId == null || anonymousId.isBlank()) {
			throw new ValidationException("Anonymous id is required");
		}
		anonymousId = anonymousId.trim();
	}

	public static AnonymousActor of(String anonymousId) {
		return new AnonymousActor(anonymousId);
	}

	public static AnonymousActor create() {
		return new AnonymousActor(UUID.randomUUID().toString());
	}

	@Override
	public ActorType type() {
		return ActorType.ANONYMOUS;
	}

	@Override
	public String id() {
		return anonymousId;
	}
}
