package com.palashvishwas.games.spring_bluff.room.adapter.in.web.response;

import java.time.Instant;

import com.palashvishwas.games.spring_bluff.room.application.result.MemberView;

public class MemberResponse {

	private String actorType;
	private String actorId;
	private String displayName;
	private String avatarImageId;
	private String role;
	private boolean online;
	private Instant joinedAt;

	public MemberResponse() {
	}

	public MemberResponse(
			String actorType,
			String actorId,
			String displayName,
			String avatarImageId,
			String role,
			boolean online,
			Instant joinedAt) {
		this.actorType = actorType;
		this.actorId = actorId;
		this.displayName = displayName;
		this.avatarImageId = avatarImageId;
		this.role = role;
		this.online = online;
		this.joinedAt = joinedAt;
	}

	public static MemberResponse from(MemberView view) {
		return new MemberResponse(
				view.actor().type().name(),
				view.actor().id(),
				view.displayName(),
				view.avatarImageId(),
				view.role().name(),
				view.online(),
				view.joinedAt());
	}

	public String getActorType() {
		return actorType;
	}

	public String getActorId() {
		return actorId;
	}

	public String getDisplayName() {
		return displayName;
	}

	public String getAvatarImageId() {
		return avatarImageId;
	}

	public String getRole() {
		return role;
	}

	public boolean isOnline() {
		return online;
	}

	public Instant getJoinedAt() {
		return joinedAt;
	}
}
