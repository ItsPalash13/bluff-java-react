package com.palashvishwas.games.spring_bluff.game.application.result;

import java.util.List;

import com.palashvishwas.games.spring_bluff.game.domain.model.Game;
import com.palashvishwas.games.spring_bluff.game.domain.model.GameStatus;
import com.palashvishwas.games.spring_bluff.game.domain.model.RoundStatus;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;

/** Public game state. Safe to broadcast to the whole room: contains no hands. */
public record GameSnapshot(
		Long id,
		String roomCode,
		GameStatus status,
		int cardsPerPlayer,
		RoundStatus roundStatus,
		Actor lead,
		List<PlayerSnapshot> players,
		int outOfPlayCount) {

	public static GameSnapshot from(Game game) {
		return new GameSnapshot(
				game.getId(),
				game.getRoomCode(),
				game.getStatus(),
				game.getSettings().cardsPerPlayer(),
				game.getCurrentRound().status(),
				game.getCurrentRound().lead(),
				game.getPlayers().stream().map(PlayerSnapshot::from).toList(),
				game.getOutOfPlay().size());
	}
}
