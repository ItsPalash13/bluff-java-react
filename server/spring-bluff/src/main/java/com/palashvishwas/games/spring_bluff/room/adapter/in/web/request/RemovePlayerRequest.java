package com.palashvishwas.games.spring_bluff.room.adapter.in.web.request;

public class RemovePlayerRequest {

	private String actorType;
	private String actorId;

	public RemovePlayerRequest() {
	}

	public String getActorType() {
		return actorType;
	}

	public void setActorType(String actorType) {
		this.actorType = actorType;
	}

	public String getActorId() {
		return actorId;
	}

	public void setActorId(String actorId) {
		this.actorId = actorId;
	}
}
