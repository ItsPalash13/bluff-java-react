package com.palashvishwas.games.spring_bluff.comment.application.result;

import java.time.Instant;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.ActorType;

public record CommentRealtimeEvent(
		String type,
		String roomCode,
		String commentId,
		ActorType actorType,
		String actorId,
		String displayName,
		String text,
		Instant createdAt) {

	public static final String COMMENT_ADDED = "COMMENT_ADDED";

	public static CommentRealtimeEvent added(
			String roomCode,
			String commentId,
			Actor actor,
			String displayName,
			String text,
			Instant createdAt) {
		return new CommentRealtimeEvent(
				COMMENT_ADDED,
				roomCode,
				commentId,
				actor.type(),
				actor.id(),
				displayName,
				text,
				createdAt);
	}
}
