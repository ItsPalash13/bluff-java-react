package com.palashvishwas.games.spring_bluff.room.domain.model.states;

import com.palashvishwas.games.spring_bluff.platform.exception.ConflictException;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomStatus;

final class OpenLockedState implements RoomState {

	static final OpenLockedState INSTANCE = new OpenLockedState();

	private OpenLockedState() {
	}

	@Override
	public Room lock(Room room) {
		return room;
	}

	@Override
	public Room unlock(Room room) {
		return room.withState(OpenUnlockedState.INSTANCE);
	}

	@Override
	public Room close(Room room) {
		return room.withState(ClosedState.INSTANCE);
	}

	@Override
	public Room delete(Room room) {
		return room.withState(DeletedState.INSTANCE);
	}

	@Override
	public void ensureJoinable(Room room) {
		throw new ConflictException(
				"This room is locked. Ask the host to unlock it before you can join.");
	}

	@Override
	public RoomStatus status() {
		return RoomStatus.OPEN;
	}

	@Override
	public boolean locked() {
		return true;
	}
}
