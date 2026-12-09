package com.palashvishwas.games.spring_bluff.room.domain.model.states;

import com.palashvishwas.games.spring_bluff.room.domain.model.Room;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomStatus;

/**
 * State pattern for room lifecycle + join gate.
 * Transitions return a new {@link Room}; invalid ops throw {@code ConflictException}.
 */
public interface RoomState {

	Room lock(Room room);

	Room unlock(Room room);

	Room close(Room room);

	Room delete(Room room);

	void ensureJoinable(Room room);

	RoomStatus status();

	boolean locked();
}
