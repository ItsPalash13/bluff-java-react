package com.palashvishwas.games.spring_bluff.room.application.port.out;

/** Whether the room currently has an in-progress game (implemented by the game module). */
public interface ActiveGameQuery {

	boolean hasInProgressGame(Long roomId);
}
