package com.palashvishwas.games.spring_bluff.room.domain.model.states;

import com.palashvishwas.games.spring_bluff.platform.exception.ConflictException;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomStatus;

final class ClosedState implements RoomState {

	static final ClosedState INSTANCE = new ClosedState();

	private ClosedState() {
	}

	@Override
	public Room lock(Room room) {
		throw new ConflictException("Room is not open");
	}

	@Override
	public Room unlock(Room room) {
		throw new ConflictException("Room is not open");
	}

	@Override
	public Room close(Room room) {
		return room;
	}

	@Override
	public Room delete(Room room) {
		return room.withState(DeletedState.INSTANCE);
	}

	@Override
	public void ensureJoinable(Room room) {
		throw new ConflictException("This room is closed and no longer accepting joins.");
	}

	@Override
	public RoomStatus status() {
		return RoomStatus.CLOSED;
	}

	@Override
	public boolean locked() {
		return false;
	}
}
