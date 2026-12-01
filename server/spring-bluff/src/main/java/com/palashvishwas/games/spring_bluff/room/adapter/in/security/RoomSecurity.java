package com.palashvishwas.games.spring_bluff.room.adapter.in.security;

import java.util.Optional;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import com.palashvishwas.games.spring_bluff.authorization.domain.PermissionCodes;
import com.palashvishwas.games.spring_bluff.room.adapter.in.web.CurrentUserResolver;
import com.palashvishwas.games.spring_bluff.room.adapter.in.web.RoomCodeResolver;
import com.palashvishwas.games.spring_bluff.room.application.port.in.RoomPermissionPort;

/**
 * Spring Security method-security adapter for room HTTP endpoints.
 * <p>
 * Used from {@code @PreAuthorize("@roomSecurity.can...(authentication, #roomCode)")} SpEL.
 * Turns the authenticated principal (+ path room code) into userId/roomId, then asks
 * {@link RoomPermissionPort}. Bridge between Spring Security's request gate and domain
 * RBAC - not catalog logic or GrantedAuthority lists for per-room roles.
 */
@Component("roomSecurity")
public class RoomSecurity {

	private final CurrentUserResolver currentUserResolver;
	private final RoomCodeResolver roomCodeResolver;
	private final RoomPermissionPort roomPermissions;

	public RoomSecurity(
			CurrentUserResolver currentUserResolver,
			RoomCodeResolver roomCodeResolver,
			RoomPermissionPort roomPermissions) {
		this.currentUserResolver = currentUserResolver;
		this.roomCodeResolver = roomCodeResolver;
		this.roomPermissions = roomPermissions;
	}

	public boolean canCreateRoom(Authentication authentication) {
		return roomPermissions.hasGlobal(userId(authentication), PermissionCodes.CREATE_ROOM);
	}

	public boolean canListRooms(Authentication authentication) {
		return authentication != null && authentication.isAuthenticated();
	}

	public boolean canJoinRoom(Authentication authentication, String roomCode) {
		return roomCodeResolver.findRoomId(roomCode).isPresent()
				&& roomPermissions.hasGlobal(userId(authentication), PermissionCodes.JOIN_ROOM);
	}

	public boolean canSpectateRoom(Authentication authentication, String roomCode) {
		return roomCodeResolver.findRoomId(roomCode).isPresent()
				&& roomPermissions.hasGlobal(userId(authentication), PermissionCodes.JOIN_ROOM_AS_SPECTATOR);
	}

	public boolean canLeaveRoom(Authentication authentication, String roomCode) {
		return hasInRoomPermission(authentication, roomCode, PermissionCodes.LEAVE_ROOM);
	}

	public boolean canLockRoom(Authentication authentication, String roomCode) {
		return hasInRoomPermission(authentication, roomCode, PermissionCodes.LOCK_ROOM);
	}

	public boolean canUnlockRoom(Authentication authentication, String roomCode) {
		return hasInRoomPermission(authentication, roomCode, PermissionCodes.UNLOCK_ROOM);
	}

	public boolean canRemovePlayer(Authentication authentication, String roomCode) {
		return hasInRoomPermission(authentication, roomCode, PermissionCodes.REMOVE_PLAYER);
	}

	public boolean canDeleteRoom(Authentication authentication, String roomCode) {
		return roomCodeResolver.findRoomId(roomCode).isPresent()
				&& roomPermissions.hasGlobal(userId(authentication), PermissionCodes.DELETE_ROOMS);
	}

	private boolean hasInRoomPermission(Authentication authentication, String roomCode, String permission) {
		Optional<Long> roomId = roomCodeResolver.findRoomId(roomCode);
		if (roomId.isEmpty()) {
			return false;
		}
		Long actorUserId = userId(authentication);
		Long resolvedRoomId = roomId.get();
		return roomPermissions.hasInRoom(actorUserId, resolvedRoomId, permission);
	}

	private Long userId(Authentication authentication) {
		return currentUserResolver.requireUserId(authentication);
	}
}
