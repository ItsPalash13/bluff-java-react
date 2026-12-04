package com.palashvishwas.games.spring_bluff.chat.application.result;

import java.time.Instant;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.ActorType;

public record ChatMessageView(
		String id,
		String roomCode,
		ActorType actorType,
		String actorId,
		String displayName,
		String text,
		Instant createdAt) {

	public static ChatMessageView from(ChatRealtimeEvent event) {
		return new ChatMessageView(
				event.messageId(),
				event.roomCode(),
				event.actorType(),
				event.actorId(),
				event.displayName(),
				event.text(),
				event.createdAt());
	}
}
