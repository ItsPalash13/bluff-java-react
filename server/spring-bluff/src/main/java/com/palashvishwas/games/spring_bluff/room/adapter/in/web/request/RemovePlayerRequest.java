package com.palashvishwas.games.spring_bluff.room.adapter.in.web.request;

public class RemovePlayerRequest {

	private Long userId;

	public RemovePlayerRequest() {
	}

	public Long getUserId() {
		return userId;
	}

	public void setUserId(Long userId) {
		this.userId = userId;
	}
}
