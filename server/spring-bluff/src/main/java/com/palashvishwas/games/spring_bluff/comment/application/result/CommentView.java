package com.palashvishwas.games.spring_bluff.comment.application.result;

import java.time.Instant;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.ActorType;

public record CommentView(
		String id,
		String roomCode,
		ActorType actorType,
		String actorId,
		String displayName,
		String text,
		Instant createdAt) {

	public static CommentView from(CommentRealtimeEvent event) {
		return new CommentView(
				event.commentId(),
				event.roomCode(),
				event.actorType(),
				event.actorId(),
				event.displayName(),
				event.text(),
				event.createdAt());
	}
}
