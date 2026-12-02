package com.palashvishwas.games.spring_bluff.room.domain.model;

import java.time.Instant;

import com.palashvishwas.games.spring_bluff.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

public class RoomMember {

	private final Long id;
	private final Long roomId;
	private final Actor actor;
	private final RoomMemberRole role;
	private final Instant joinedAt;

	private RoomMember(Long id, Long roomId, Actor actor, RoomMemberRole role, Instant joinedAt) {
		this.id = id;
		this.roomId = roomId;
		this.actor = actor;
		this.role = role;
		this.joinedAt = joinedAt;
	}

	public static RoomMember join(Long roomId, Actor actor, RoomMemberRole role) {
		if (roomId == null || actor == null || role == null) {
			throw new ValidationException("Room, actor and role are required");
		}
		return new RoomMember(null, roomId, actor, role, Instant.now());
	}

	public static RoomMember restore(Long id, Long roomId, Actor actor, RoomMemberRole role, Instant joinedAt) {
		return new RoomMember(id, roomId, actor, role, joinedAt);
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

	public Instant getJoinedAt() {
		return joinedAt;
	}
}
