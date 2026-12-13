package com.palashvishwas.games.spring_bluff.feed.application.result;

import java.time.Instant;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.ActorType;

public record FeedItemView(
		String id,
		String roomCode,
		ActorType actorType,
		String actorId,
		String displayName,
		String text,
		Instant createdAt) {

	public static FeedItemView from(FeedRealtimeEvent event) {
		return new FeedItemView(
				event.messageId(),
				event.roomCode(),
				event.actorType(),
				event.actorId(),
				event.displayName(),
				event.text(),
				event.createdAt());
	}
}
