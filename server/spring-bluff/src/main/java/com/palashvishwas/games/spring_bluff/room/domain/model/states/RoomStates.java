package com.palashvishwas.games.spring_bluff.room.domain.model.states;

import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomStatus;

/** Maps persisted {@link RoomStatus} + locked flag ↔ state objects. */
public final class RoomStates {

	private RoomStates() {
	}

	public static RoomState openUnlocked() {
		return OpenUnlockedState.INSTANCE;
	}

	public static RoomState of(RoomStatus status, boolean locked) {
		if (status == null) {
			throw new ValidationException("Room status is required");
		}
		return switch (status) {
			case OPEN -> locked ? OpenLockedState.INSTANCE : OpenUnlockedState.INSTANCE;
			case CLOSED -> ClosedState.INSTANCE;
			case DELETED -> DeletedState.INSTANCE;
		};
	}
}
