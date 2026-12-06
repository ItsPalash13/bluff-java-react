package com.palashvishwas.games.spring_bluff.auth.authorization.domain;

/**
 * Canonical permission strings stored in the catalog and checked by {@code AuthorizationChecker}.
 * Not Spring Security {@code GrantedAuthority} names — keep them in sync with the seeder.
 */
public final class PermissionCodes {

	public static final String CREATE_ROOM = "CREATE_ROOM";
	public static final String JOIN_ROOM = "JOIN_ROOM";
	public static final String JOIN_ROOM_AS_SPECTATOR = "JOIN_ROOM_AS_SPECTATOR";
	public static final String LEAVE_ROOM = "LEAVE_ROOM";
	public static final String REMOVE_PLAYER = "REMOVE_PLAYER";
	public static final String LOCK_ROOM = "LOCK_ROOM";
	public static final String UNLOCK_ROOM = "UNLOCK_ROOM";
	public static final String START_GAME = "START_GAME";
	public static final String VIEW_ALL_ROOMS = "VIEW_ALL_ROOMS";
	public static final String DELETE_ROOMS = "DELETE_ROOMS";
	public static final String ADD_USER = "ADD_USER";
	public static final String EDIT_USER = "EDIT_USER";
	public static final String DELETE_USERS = "DELETE_USERS";

	private PermissionCodes() {
	}
}
