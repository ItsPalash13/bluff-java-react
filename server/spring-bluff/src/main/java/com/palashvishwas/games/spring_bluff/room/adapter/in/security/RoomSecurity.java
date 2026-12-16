package com.palashvishwas.games.spring_bluff.room.adapter.in.security;

import java.util.Optional;

import org.springframework.stereotype.Component;

import com.palashvishwas.games.spring_bluff.identity.actor.application.port.in.CurrentActor;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.auth.authorization.domain.PermissionCodes;
import com.palashvishwas.games.spring_bluff.room.adapter.in.web.RoomCodeResolver;
import com.palashvishwas.games.spring_bluff.room.application.port.in.RoomPermissionPort;

/**
 * Spring Security method-security adapter for room HTTP endpoints.
 * <p>
 * Used from {@code @PreAuthorize("@roomSecurity.can...(authentication, #roomCode)")} SpEL.
 * Resolves the current {@link Actor}, then asks {@link RoomPermissionPort}.
 */
@Component("roomSecurity")
public class RoomSecurity {

	private final CurrentActor currentActor;
	private final RoomCodeResolver roomCodeResolver;
	private final RoomPermissionPort roomPermissions;

	public RoomSecurity(
			CurrentActor currentActor,
			RoomCodeResolver roomCodeResolver,
			RoomPermissionPort roomPermissions) {
		this.currentActor = currentActor;
		this.roomCodeResolver = roomCodeResolver;
		this.roomPermissions = roomPermissions;
	}

	public boolean canCreateRoom() {
		return roomPermissions.hasGlobal(currentActor.requireActor(), PermissionCodes.CREATE_ROOM);
	}

	public boolean canListRooms() {
		try {
			currentActor.requireActor();
			return true;
		} catch (RuntimeException ex) {
			return false;
		}
	}

	/**
	 * Permission only — missing rooms are rejected later with {@code 404 Room not found}
	 * (not {@code 403 Access denied}).
	 */
	public boolean canJoinRoom(String roomCode) {
		return roomPermissions.hasGlobal(currentActor.requireActor(), PermissionCodes.JOIN_ROOM);
	}

	/** Same as {@link #canJoinRoom}: existence is checked in the controller / use case. */
	public boolean canSpectateRoom(String roomCode) {
		return roomPermissions.hasGlobal(currentActor.requireActor(), PermissionCodes.JOIN_ROOM_AS_SPECTATOR);
	}

	public boolean canGetRoom(String roomCode) {
		return hasInRoomPermission(roomCode, PermissionCodes.LEAVE_ROOM);
	}

	public boolean canLeaveRoom(String roomCode) {
		return hasInRoomPermission(roomCode, PermissionCodes.LEAVE_ROOM);
	}

	/** Same membership gate as leave — update own display name / avatar. */
	public boolean canUpdateProfile(String roomCode) {
		return hasInRoomPermission(roomCode, PermissionCodes.LEAVE_ROOM);
	}

	/** Member-only room feed (fan-out). */
	public boolean canPostFeed(String roomCode) {
		return hasInRoomPermission(roomCode, PermissionCodes.LEAVE_ROOM);
	}

	public boolean canLockRoom(String roomCode) {
		return hasInRoomPermission(roomCode, PermissionCodes.LOCK_ROOM);
	}

	public boolean canUnlockRoom(String roomCode) {
		return hasInRoomPermission(roomCode, PermissionCodes.UNLOCK_ROOM);
	}

	public boolean canStartGame(String roomCode) {
		return hasInRoomPermission(roomCode, PermissionCodes.START_GAME);
	}

	public boolean canRemovePlayer(String roomCode) {
		return hasInRoomPermission(roomCode, PermissionCodes.REMOVE_PLAYER);
	}

	public boolean canDeleteRoom(String roomCode) {
		return roomCodeResolver.findRoomId(roomCode).isPresent()
				&& roomPermissions.hasGlobal(currentActor.requireActor(), PermissionCodes.DELETE_ROOMS);
	}

	private boolean hasInRoomPermission(String roomCode, String permission) {
		Optional<Long> roomId = roomCodeResolver.findRoomId(roomCode);
		if (roomId.isEmpty()) {
			return false;
		}
		Actor actor = currentActor.requireActor();
		return roomPermissions.hasInRoom(actor, roomId.get(), permission);
	}
}
