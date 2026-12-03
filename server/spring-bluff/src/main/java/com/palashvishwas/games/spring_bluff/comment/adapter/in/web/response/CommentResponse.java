package com.palashvishwas.games.spring_bluff.comment.adapter.in.web.response;

import java.time.Instant;

import com.palashvishwas.games.spring_bluff.comment.application.result.CommentView;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.ActorType;

public class CommentResponse {

	private String id;
	private String roomCode;
	private ActorType actorType;
	private String actorId;
	private String displayName;
	private String text;
	private Instant createdAt;

	public CommentResponse() {
	}

	public static CommentResponse from(CommentView view) {
		CommentResponse response = new CommentResponse();
		response.id = view.id();
		response.roomCode = view.roomCode();
		response.actorType = view.actorType();
		response.actorId = view.actorId();
		response.displayName = view.displayName();
		response.text = view.text();
		response.createdAt = view.createdAt();
		return response;
	}

	public String getId() {
		return id;
	}

	public String getRoomCode() {
		return roomCode;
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
