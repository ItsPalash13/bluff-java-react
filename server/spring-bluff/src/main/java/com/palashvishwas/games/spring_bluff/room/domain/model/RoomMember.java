package com.palashvishwas.games.spring_bluff.room.domain.model;

import java.time.Instant;

import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

public class RoomMember {

	private final Long id;
	private final Long roomId;
	private final Long userId;
	private final RoomMemberRole role;
	private final Instant joinedAt;

	private RoomMember(Long id, Long roomId, Long userId, RoomMemberRole role, Instant joinedAt) {
		this.id = id;
		this.roomId = roomId;
		this.userId = userId;
		this.role = role;
		this.joinedAt = joinedAt;
	}

	public static RoomMember join(Long roomId, Long userId, RoomMemberRole role) {
		if (roomId == null || userId == null || role == null) {
			throw new ValidationException("Room, user and role are required");
		}
		return new RoomMember(null, roomId, userId, role, Instant.now());
	}

	public static RoomMember restore(Long id, Long roomId, Long userId, RoomMemberRole role, Instant joinedAt) {
		return new RoomMember(id, roomId, userId, role, joinedAt);
	}

	public Long getId() {
		return id;
	}

	public Long getRoomId() {
		return roomId;
	}

	public Long getUserId() {
		return userId;
	}

	public RoomMemberRole getRole() {
		return role;
	}

	public Instant getJoinedAt() {
		return joinedAt;
	}
}
