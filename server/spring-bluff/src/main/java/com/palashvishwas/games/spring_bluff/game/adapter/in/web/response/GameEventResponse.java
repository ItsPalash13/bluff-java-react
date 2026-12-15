package com.palashvishwas.games.spring_bluff.game.adapter.in.web.response;

import java.util.List;

import com.palashvishwas.games.spring_bluff.game.application.result.GameRealtimeEvent;

/** Room-topic payload. Clients refetch their hand via GET when they see GAME_STARTED. */
public record GameEventResponse(
		String type,
		String roomCode,
		GameStateResponse game,
		ActorResponse subject,
		ActorResponse related,
		String reason,
		List<CardResponse> cards) {

	public static GameEventResponse from(GameRealtimeEvent event) {
		return new GameEventResponse(
				event.type(),
				event.roomCode(),
				GameStateResponse.from(event.game()),
				ActorResponse.from(event.subject()),
				ActorResponse.from(event.related()),
				event.reason(),
				event.cards().stream().map(CardResponse::from).toList());
	}
}
