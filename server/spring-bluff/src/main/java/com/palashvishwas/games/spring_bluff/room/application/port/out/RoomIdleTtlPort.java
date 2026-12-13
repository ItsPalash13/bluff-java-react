package com.palashvishwas.games.spring_bluff.room.application.port.out;

/**
 * Per-room idle expiry (single-node scheduler). {@link #touch} resets the TTL;
 * {@link #cancel} stops it (e.g. room already closed).
 */
public interface RoomIdleTtlPort {

	void touch(String roomCode);

	void cancel(String roomCode);

	/** True when {@code generation} is still the active schedule for this room. */
	boolean matchesGeneration(String roomCode, long generation);
}
