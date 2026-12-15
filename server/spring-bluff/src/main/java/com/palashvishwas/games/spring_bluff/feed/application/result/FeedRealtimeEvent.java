package com.palashvishwas.games.spring_bluff.feed.application.result;

import java.time.Instant;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.ActorType;

public record FeedRealtimeEvent(
		String type,
		String roomCode,
		String messageId,
		ActorType actorType,
		String actorId,
		String displayName,
		String text,
		Instant createdAt,
		String kind) {

	public static final String FEED_ITEM_ADDED = "FEED_ITEM_ADDED";
	public static final String FEED_SYSTEM_ITEM = "FEED_SYSTEM_ITEM";

	public static final String KIND_USER = "user";
	public static final String KIND_SYSTEM = "system";

	public static FeedRealtimeEvent added(
			String roomCode,
			String messageId,
			Actor actor,
			String displayName,
			String text,
			Instant createdAt) {
		return new FeedRealtimeEvent(
				FEED_ITEM_ADDED,
				roomCode,
				messageId,
				actor.type(),
				actor.id(),
				displayName,
				text,
				createdAt,
				KIND_USER);
	}

	public static FeedRealtimeEvent system(
			String roomCode,
			String messageId,
			String text,
			Instant createdAt) {
		return system(roomCode, messageId, null, "System", text, createdAt);
	}

	/** System / action line, optionally attributed to a player (for seat speech bubbles). */
	public static FeedRealtimeEvent system(
			String roomCode,
			String messageId,
			Actor actor,
			String displayName,
			String text,
			Instant createdAt) {
		return new FeedRealtimeEvent(
				FEED_SYSTEM_ITEM,
				roomCode,
				messageId,
				actor != null ? actor.type() : null,
				actor != null ? actor.id() : null,
				displayName != null && !displayName.isBlank()
						? displayName
						: (actor != null ? null : "System"),
				text,
				createdAt,
				KIND_SYSTEM);
	}

	public boolean isSystem() {
		return KIND_SYSTEM.equals(kind);
	}
}
