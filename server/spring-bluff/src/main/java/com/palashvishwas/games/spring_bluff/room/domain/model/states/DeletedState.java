package com.palashvishwas.games.spring_bluff.room.domain.model.states;

import com.palashvishwas.games.spring_bluff.platform.exception.ConflictException;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomStatus;

final class DeletedState implements RoomState {

	static final DeletedState INSTANCE = new DeletedState();

	private DeletedState() {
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
		throw new ConflictException("Room is not open");
	}

	@Override
	public Room delete(Room room) {
		return room;
	}

	@Override
	public void ensureJoinable(Room room) {
		throw new ConflictException("This room no longer exists.");
	}

	@Override
	public RoomStatus status() {
		return RoomStatus.DELETED;
	}

	@Override
	public boolean locked() {
		return false;
	}
}
