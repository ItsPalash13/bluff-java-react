package com.palashvishwas.games.spring_bluff.room.application.port.in;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.ForbiddenException;

public interface RoomPermissionPort {

	boolean hasInRoom(Actor actor, Long roomId, String permission);

	boolean hasGlobal(Actor actor, String permission);

	default void requireInRoom(Actor actor, Long roomId, String permission) {
		if (!hasInRoom(actor, roomId, permission)) {
			throw new ForbiddenException("Not allowed: " + permission);
		}
	}

	default void requireGlobal(Actor actor, String permission) {
		if (!hasGlobal(actor, permission)) {
			throw new ForbiddenException("Not allowed: " + permission);
		}
	}
}
