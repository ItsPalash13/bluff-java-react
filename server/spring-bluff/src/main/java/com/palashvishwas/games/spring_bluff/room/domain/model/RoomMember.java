package com.palashvishwas.games.spring_bluff.room.domain.model;

import java.time.Instant;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

public class RoomMember {

	private final Long id;
	private final Long roomId;
	private final Actor actor;
	private final RoomMemberRole role;
	private final String displayName;
	private final Instant joinedAt;

	private RoomMember(
			Long id,
			Long roomId,
			Actor actor,
			RoomMemberRole role,
			String displayName,
			Instant joinedAt) {
		this.id = id;
		this.roomId = roomId;
		this.actor = actor;
		this.role = role;
		this.displayName = displayName;
		this.joinedAt = joinedAt;
	}

	public static RoomMember join(Long roomId, Actor actor, RoomMemberRole role, String displayName) {
		if (roomId == null || actor == null || role == null) {
			throw new ValidationException("Room, actor and role are required");
		}
		return new RoomMember(null, roomId, actor, role, normalizeName(displayName), Instant.now());
	}

	public static RoomMember join(Long roomId, Actor actor, RoomMemberRole role) {
		return join(roomId, actor, role, null);
	}

	public static RoomMember restore(
			Long id,
			Long roomId,
			Actor actor,
			RoomMemberRole role,
			String displayName,
			Instant joinedAt) {
		return new RoomMember(id, roomId, actor, role, displayName, joinedAt);
	}

	public RoomMember withRole(RoomMemberRole newRole) {
		if (newRole == null) {
			throw new ValidationException("Role is required");
		}
		if (newRole == role) {
			return this;
		}
		return new RoomMember(id, roomId, actor, newRole, displayName, joinedAt);
	}

	private static String normalizeName(String displayName) {
		if (displayName == null || displayName.isBlank()) {
			return null;
		}
		return displayName.trim();
	}

	public Long getId() {
		return id;
	}

	public Long getRoomId() {
		return roomId;
	}

	public Actor getActor() {
		return actor;
	}

	public RoomMemberRole getRole() {
		return role;
	}

	public String getDisplayName() {
		return displayName;
	}

	public Instant getJoinedAt() {
		return joinedAt;
	}
}
