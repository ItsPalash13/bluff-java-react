package com.palashvishwas.games.spring_bluff.identity.actor.domain;

/**
 * Whoever is performing an action: a registered user or an anonymous visitor.
 * Not a Spring Security principal and not a substitute for {@code User}.
 */
public sealed interface Actor permits UserActor, AnonymousActor {

	ActorType type();

	/** Stable id within {@link #type()} — user id digits, or anonymous UUID string. */
	String id();

	/** Key for rate limiting and logs; independent of IP. */
	default String rateLimitKey() {
		return type().name() + ":" + id();
	}

	static Actor of(ActorType type, String id) {
		return switch (type) {
			case USER -> UserActor.of(id);
			case ANONYMOUS -> AnonymousActor.of(id);
		};
	}
}
