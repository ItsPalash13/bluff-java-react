package com.palashvishwas.games.spring_bluff.game.application.port.out;

import java.util.Optional;

import com.palashvishwas.games.spring_bluff.game.domain.model.Game;

/** One game per room code at a time; a new start replaces the previous one. */
public interface GameRepository {

	/** Assigns an id when the game has none. */
	Game save(Game game);

	Optional<Game> findByRoomCode(String roomCode);

	void deleteByRoomCode(String roomCode);
}
