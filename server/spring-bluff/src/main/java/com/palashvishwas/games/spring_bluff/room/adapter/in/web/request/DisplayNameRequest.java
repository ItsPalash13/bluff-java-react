package com.palashvishwas.games.spring_bluff.room.adapter.in.web.request;

public class DisplayNameRequest {

	private String displayName;
	private String avatarImageId;

	public String getDisplayName() {
		return displayName;
	}

	public void setDisplayName(String displayName) {
		this.displayName = displayName;
	}

	public String getAvatarImageId() {
		return avatarImageId;
	}

	public void setAvatarImageId(String avatarImageId) {
		this.avatarImageId = avatarImageId;
	}
}
