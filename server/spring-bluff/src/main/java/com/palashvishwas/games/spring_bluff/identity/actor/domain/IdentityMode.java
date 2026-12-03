package com.palashvishwas.games.spring_bluff.identity.actor.domain;

/**
 * How the application admits Actors at the edge.
 * Does not change room or authorization business rules — only resolution and auth endpoints.
 */
public enum IdentityMode {
	/** Signup/login required; anonymous visitors are rejected. */
	AUTHENTICATED,
	/** Signup/login disabled; every visitor is an anonymous Actor. */
	ANONYMOUS,
	/** Signup/login available; unauthenticated visitors get an anonymous Actor. */
	OPTIONAL
}
