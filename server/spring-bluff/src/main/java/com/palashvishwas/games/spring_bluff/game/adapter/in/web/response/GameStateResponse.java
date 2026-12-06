package com.palashvishwas.games.spring_bluff.game.adapter.in.web.response;

import java.util.List;

import com.palashvishwas.games.spring_bluff.game.application.result.GameSnapshot;

/** Public game state: identical for every viewer, no hands. */
public record GameStateResponse(
		Long id,
		String roomCode,
		String status,
		int cardsPerPlayer,
		String roundStatus,
		ActorResponse lead,
		List<PlayerResponse> players,
		int outOfPlayCount) {

	public static GameStateResponse from(GameSnapshot snapshot) {
		return new GameStateResponse(
				snapshot.id(),
				snapshot.roomCode(),
				snapshot.status().name(),
				snapshot.cardsPerPlayer(),
				snapshot.roundStatus().name(),
				ActorResponse.from(snapshot.lead()),
				snapshot.players().stream().map(PlayerResponse::from).toList(),
				snapshot.outOfPlayCount());
	}
}
