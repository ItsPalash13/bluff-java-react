package com.palashvishwas.games.spring_bluff.room.application.port.in;

import com.palashvishwas.games.spring_bluff.platform.exception.ForbiddenException;

/**
 * Room-scoped and global permission checks used by use cases and security adapters.
 */
public interface RoomPermissionPort {

	boolean hasInRoom(Long userId, Long roomId, String permission);

	boolean hasGlobal(Long userId, String permission);

	default void requireInRoom(Long userId, Long roomId, String permission) {
		if (!hasInRoom(userId, roomId, permission)) {
			throw new ForbiddenException("Not allowed: " + permission);
		}
	}

	default void requireGlobal(Long userId, String permission) {
		if (!hasGlobal(userId, permission)) {
			throw new ForbiddenException("Not allowed: " + permission);
		}
	}
}
