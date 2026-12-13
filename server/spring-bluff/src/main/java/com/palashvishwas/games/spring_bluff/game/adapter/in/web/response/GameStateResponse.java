package com.palashvishwas.games.spring_bluff.game.adapter.in.web.response;

import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.palashvishwas.games.spring_bluff.game.application.result.GameSnapshot;

/** Public game state: identical for every viewer, no hands. */
public record GameStateResponse(
		Long id,
		String roomCode,
		String status,
		long revision,
		int cardsPerPlayer,
		long turnTimeoutSeconds,
		String roundStatus,
		ActorResponse lead,
		ActorResponse currentPlayer,
		String declaredRank,
		int pileCardCount,
		int lastPlayCardCount,
		ActorResponse lastPlayActor,
		/** ISO-8601 UTC deadline; clients tick countdown locally from this. */
		@JsonFormat(shape = JsonFormat.Shape.STRING)
		Instant actionDeadlineAt,
		List<PlayerResponse> players,
		List<ActorResponse> winners,
		ActorResponse pendingEmptyActor,
		int outOfPlayCount) {

	public static GameStateResponse from(GameSnapshot snapshot) {
		List<ActorResponse> winners = snapshot.winners() == null
				? List.of()
				: snapshot.winners().stream().map(ActorResponse::from).toList();
		return new GameStateResponse(
				snapshot.id(),
				snapshot.roomCode(),
				snapshot.status().name(),
				snapshot.revision(),
				snapshot.cardsPerPlayer(),
				snapshot.turnTimeoutSeconds(),
				snapshot.roundStatus().name(),
				ActorResponse.from(snapshot.lead()),
				ActorResponse.from(snapshot.currentPlayer()),
				snapshot.declaredRank() == null ? null : snapshot.declaredRank().name(),
				snapshot.pileCardCount(),
				snapshot.lastPlayCardCount(),
				ActorResponse.from(snapshot.lastPlayActor()),
				snapshot.actionDeadlineAt(),
				snapshot.players().stream().map(PlayerResponse::from).toList(),
				winners,
				ActorResponse.from(snapshot.pendingEmptyActor()),
				snapshot.outOfPlayCount());
	}
}
