package com.palashvishwas.games.spring_bluff.chat.application.result;

import java.time.Instant;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.ActorType;

public record ChatRealtimeEvent(
		String type,
		String roomCode,
		String messageId,
		ActorType actorType,
		String actorId,
		String displayName,
		String text,
		Instant createdAt) {

	public static final String CHAT_MESSAGE_ADDED = "CHAT_MESSAGE_ADDED";

	public static ChatRealtimeEvent added(
			String roomCode,
			String messageId,
			Actor actor,
			String displayName,
			String text,
			Instant createdAt) {
		return new ChatRealtimeEvent(
				CHAT_MESSAGE_ADDED,
				roomCode,
				messageId,
				actor.type(),
				actor.id(),
				displayName,
				text,
				createdAt);
	}
}
