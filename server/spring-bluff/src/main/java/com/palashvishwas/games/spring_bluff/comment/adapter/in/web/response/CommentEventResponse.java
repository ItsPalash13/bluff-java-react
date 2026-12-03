package com.palashvishwas.games.spring_bluff.comment.adapter.in.web.response;

import java.time.Instant;

import com.palashvishwas.games.spring_bluff.comment.application.result.CommentRealtimeEvent;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.ActorType;

public class CommentEventResponse {

	private String type;
	private String roomCode;
	private String commentId;
	private ActorType actorType;
	private String actorId;
	private String displayName;
	private String text;
	private Instant createdAt;

	public CommentEventResponse() {
	}

	public static CommentEventResponse from(CommentRealtimeEvent event) {
		CommentEventResponse response = new CommentEventResponse();
		response.type = event.type();
		response.roomCode = event.roomCode();
		response.commentId = event.commentId();
		response.actorType = event.actorType();
		response.actorId = event.actorId();
		response.displayName = event.displayName();
		response.text = event.text();
		response.createdAt = event.createdAt();
		return response;
	}

	public String getType() {
		return type;
	}

	public String getRoomCode() {
		return roomCode;
	}

	public String getCommentId() {
		return commentId;
	}

	public ActorType getActorType() {
		return actorType;
	}

	public String getActorId() {
		return actorId;
	}

	public String getDisplayName() {
		return displayName;
	}

	public String getText() {
		return text;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
