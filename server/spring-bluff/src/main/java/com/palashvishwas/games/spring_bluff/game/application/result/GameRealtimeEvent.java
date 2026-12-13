package com.palashvishwas.games.spring_bluff.game.application.result;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;

/**
 * Broadcast on the room topic. Carries public state only; hands are fetched per player over HTTP.
 */
public record GameRealtimeEvent(
		String type,
		String roomCode,
		GameSnapshot game,
		Actor subject,
		String reason) {

	public static final String GAME_STARTED = "GAME_STARTED";
	public static final String GAME_CARDS_PLAYED = "GAME_CARDS_PLAYED";
	public static final String GAME_PASSED = "GAME_PASSED";
	public static final String GAME_FLUSHED = "GAME_FLUSHED";
	public static final String GAME_CHALLENGED = "GAME_CHALLENGED";
	public static final String GAME_TURN_TIMEOUT = "GAME_TURN_TIMEOUT";
	public static final String GAME_PLAYER_DISCONNECTED = "GAME_PLAYER_DISCONNECTED";
	public static final String GAME_PLAYER_RECONNECTED = "GAME_PLAYER_RECONNECTED";
	public static final String GAME_PLAYER_REMOVED = "GAME_PLAYER_REMOVED";
	/** @deprecated Prefer {@link #GAME_ENDED}; kept for older clients. */
	public static final String GAME_ABORTED = "GAME_ABORTED";
	/** Game finished (&lt; 2 still playing) or otherwise ended; snapshot carries winners. */
	public static final String GAME_ENDED = "GAME_ENDED";

	public static GameRealtimeEvent of(String type, GameSnapshot game, Actor subject, String reason) {
		return new GameRealtimeEvent(type, game.roomCode(), game, subject, reason);
	}
}
