package com.palashvishwas.games.spring_bluff.identity.actor.domain;

import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

/**
 * Authenticated registered user acting in the system. References the User id only.
 */
public record UserActor(long userId) implements Actor {

	public UserActor {
		if (userId <= 0) {
			throw new ValidationException("User id is required");
		}
	}

	public static UserActor of(long userId) {
		return new UserActor(userId);
	}

	public static UserActor of(String id) {
		try {
			return of(Long.parseLong(id));
		} catch (NumberFormatException ex) {
			throw new ValidationException("Invalid user actor id");
		}
	}

	@Override
	public ActorType type() {
		return ActorType.USER;
	}

	@Override
	public String id() {
		return Long.toString(userId);
	}
}
