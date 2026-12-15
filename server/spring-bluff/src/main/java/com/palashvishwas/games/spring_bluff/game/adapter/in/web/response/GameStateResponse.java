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
		/** ISO-8601 UTC deadline (debug / legacy). Prefer {@link #remainingActionSeconds}. */
		@JsonFormat(shape = JsonFormat.Shape.STRING)
		Instant actionDeadlineAt,
		/**
		 * Seconds left on the action clock at serialize time (server clock).
		 * Clients should count down from this — not from device time vs {@link #actionDeadlineAt}.
		 */
		Integer remainingActionSeconds,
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
				remainingSeconds(snapshot.actionDeadlineAt()),
				snapshot.players().stream().map(PlayerResponse::from).toList(),
				winners,
				ActorResponse.from(snapshot.pendingEmptyActor()),
				snapshot.outOfPlayCount());
	}

	/** Ceil remaining whole seconds; {@code null} when there is no deadline. */
	static Integer remainingSeconds(Instant deadline) {
		if (deadline == null) {
			return null;
		}
		long millis = deadline.toEpochMilli() - Instant.now().toEpochMilli();
		if (millis <= 0) {
			return 0;
		}
		return (int) Math.ceil(millis / 1000.0);
	}
}
