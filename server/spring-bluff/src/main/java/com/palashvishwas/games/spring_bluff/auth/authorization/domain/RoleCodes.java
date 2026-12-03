package com.palashvishwas.games.spring_bluff.auth.authorization.domain;

public final class RoleCodes {

	public static final String USER = "USER";
	/** Implied for anonymous Actors — never assigned via user_role. */
	public static final String ANONYMOUS = "ANONYMOUS";
	public static final String PLAYER = "PLAYER";
	public static final String SPECTATOR = "SPECTATOR";
	public static final String ROOM_ADMIN = "ROOM_ADMIN";
	public static final String SUPER_ADMIN = "SUPER_ADMIN";

	private RoleCodes() {
	}
}
