package com.palashvishwas.games.spring_bluff.game.adapter.in.web.response;

import com.palashvishwas.games.spring_bluff.game.application.result.GameRealtimeEvent;

/** Room-topic payload. Clients refetch their hand via GET when they see GAME_STARTED. */
public record GameEventResponse(
		String type,
		String roomCode,
		GameStateResponse game,
		ActorResponse subject,
		String reason) {

	public static GameEventResponse from(GameRealtimeEvent event) {
		return new GameEventResponse(
				event.type(),
				event.roomCode(),
				GameStateResponse.from(event.game()),
				ActorResponse.from(event.subject()),
				event.reason());
	}
}
