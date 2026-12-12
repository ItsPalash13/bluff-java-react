package com.palashvishwas.games.spring_bluff.chat.adapter.in.web.response;

import java.time.Instant;

import com.palashvishwas.games.spring_bluff.chat.application.result.ChatRealtimeEvent;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.ActorType;

public class ChatEventResponse {

	private String type;
	private String roomCode;
	private String messageId;
	private ActorType actorType;
	private String actorId;
	private String displayName;
	private String text;
	private Instant createdAt;
	private String kind;

	public ChatEventResponse() {
	}

	public static ChatEventResponse from(ChatRealtimeEvent event) {
		ChatEventResponse response = new ChatEventResponse();
		response.type = event.type();
		response.roomCode = event.roomCode();
		response.messageId = event.messageId();
		response.actorType = event.actorType();
		response.actorId = event.actorId();
		response.displayName = event.displayName();
		response.text = event.text();
		response.createdAt = event.createdAt();
		response.kind = event.kind();
		return response;
	}

	public String getType() {
		return type;
	}

	public String getRoomCode() {
		return roomCode;
	}

	public String getMessageId() {
		return messageId;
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

	public String getKind() {
		return kind;
	}
}
