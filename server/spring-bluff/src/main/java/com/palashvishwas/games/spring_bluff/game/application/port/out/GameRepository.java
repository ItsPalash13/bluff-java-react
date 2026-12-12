package com.palashvishwas.games.spring_bluff.game.application.port.out;

import java.util.Optional;

import com.palashvishwas.games.spring_bluff.game.domain.model.Game;

/** One game per room code at a time; a new start replaces a finished/aborted game. */
public interface GameRepository {

	/** Assigns an id when the game has none. Overwrites any previous game for the room. */
	Game save(Game game);

	/**
	 * Saves {@code game} only when no {@code IN_PROGRESS} game exists for that room.
	 * @return empty when an active game already exists
	 */
	Optional<Game> saveIfNoActive(Game game);

	Optional<Game> findByRoomCode(String roomCode);

	/** True when an {@code IN_PROGRESS} game exists for this room id. */
	boolean hasInProgressGame(Long roomId);

	void deleteByRoomCode(String roomCode);
}
