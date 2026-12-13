package com.palashvishwas.games.spring_bluff.room.application.port.in;

/** Closes a room that hit its idle TTL (no permission check — system action). */
public interface ExpireIdleRoomUseCase {

	void expire(String roomCode, long expectedGeneration);
}
