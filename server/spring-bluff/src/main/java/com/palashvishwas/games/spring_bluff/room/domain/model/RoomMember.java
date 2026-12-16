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
	private final String avatarImageId;
	private final Instant joinedAt;

	private RoomMember(
			Long id,
			Long roomId,
			Actor actor,
			RoomMemberRole role,
			String displayName,
			String avatarImageId,
			Instant joinedAt) {
		this.id = id;
		this.roomId = roomId;
		this.actor = actor;
		this.role = role;
		this.displayName = displayName;
		this.avatarImageId = avatarImageId;
		this.joinedAt = joinedAt;
	}

	public static RoomMember join(
			Long roomId,
			Actor actor,
			RoomMemberRole role,
			String displayName,
			String avatarImageId) {
		if (roomId == null || actor == null || role == null) {
			throw new ValidationException("Room, actor and role are required");
		}
		return new RoomMember(
				null,
				roomId,
				actor,
				role,
				normalizeName(displayName),
				AvatarImageIds.normalize(avatarImageId),
				Instant.now());
	}

	public static RoomMember join(Long roomId, Actor actor, RoomMemberRole role, String displayName) {
		return join(roomId, actor, role, displayName, null);
	}

	public static RoomMember join(Long roomId, Actor actor, RoomMemberRole role) {
		return join(roomId, actor, role, null, null);
	}

	public static RoomMember restore(
			Long id,
			Long roomId,
			Actor actor,
			RoomMemberRole role,
			String displayName,
			String avatarImageId,
			Instant joinedAt) {
		return new RoomMember(id, roomId, actor, role, displayName, avatarImageId, joinedAt);
	}

	/** @deprecated Prefer restore with avatarImageId. */
	public static RoomMember restore(
			Long id,
			Long roomId,
			Actor actor,
			RoomMemberRole role,
			String displayName,
			Instant joinedAt) {
		return restore(id, roomId, actor, role, displayName, null, joinedAt);
	}

	public RoomMember withRole(RoomMemberRole newRole) {
		if (newRole == null) {
			throw new ValidationException("Role is required");
		}
		if (newRole == role) {
			return this;
		}
		return new RoomMember(id, roomId, actor, newRole, displayName, avatarImageId, joinedAt);
	}

	public RoomMember withProfile(String newDisplayName, String newAvatarImageId) {
		String name = normalizeName(newDisplayName);
		String avatar = AvatarImageIds.normalize(newAvatarImageId);
		if (java.util.Objects.equals(name, displayName) && java.util.Objects.equals(avatar, avatarImageId)) {
			return this;
		}
		return new RoomMember(id, roomId, actor, role, name, avatar, joinedAt);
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

	public String getAvatarImageId() {
		return avatarImageId;
	}

	public Instant getJoinedAt() {
		return joinedAt;
	}
}
