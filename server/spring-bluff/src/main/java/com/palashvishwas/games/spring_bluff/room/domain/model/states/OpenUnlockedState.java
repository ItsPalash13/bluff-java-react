package com.palashvishwas.games.spring_bluff.room.domain.model.states;

import com.palashvishwas.games.spring_bluff.room.domain.model.Room;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomStatus;

final class OpenUnlockedState implements RoomState {

	static final OpenUnlockedState INSTANCE = new OpenUnlockedState();

	private OpenUnlockedState() {
	}

	@Override
	public Room lock(Room room) {
		return room.withState(OpenLockedState.INSTANCE);
	}

	@Override
	public Room unlock(Room room) {
		return room;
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
		// open + unlocked
	}

	@Override
	public RoomStatus status() {
		return RoomStatus.OPEN;
	}

	@Override
	public boolean locked() {
		return false;
	}
}
