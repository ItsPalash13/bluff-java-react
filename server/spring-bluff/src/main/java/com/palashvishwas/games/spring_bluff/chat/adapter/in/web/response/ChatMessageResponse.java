package com.palashvishwas.games.spring_bluff.chat.adapter.in.web.response;

import java.time.Instant;

import com.palashvishwas.games.spring_bluff.chat.application.result.ChatMessageView;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.ActorType;

public class ChatMessageResponse {

	private String id;
	private String roomCode;
	private ActorType actorType;
	private String actorId;
	private String displayName;
	private String text;
	private Instant createdAt;

	public ChatMessageResponse() {
	}

	public static ChatMessageResponse from(ChatMessageView view) {
		ChatMessageResponse response = new ChatMessageResponse();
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
