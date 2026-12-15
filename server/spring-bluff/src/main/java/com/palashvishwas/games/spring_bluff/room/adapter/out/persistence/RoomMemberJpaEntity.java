package com.palashvishwas.games.spring_bluff.room.adapter.out.persistence;

import java.time.Instant;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.ActorType;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMemberRole;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
		name = "room_members",
		uniqueConstraints = @UniqueConstraint(columnNames = { "room_id", "actor_type", "actor_id" }))
public class RoomMemberJpaEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "room_id", nullable = false)
	private Long roomId;

	@Enumerated(EnumType.STRING)
	@Column(name = "actor_type", nullable = false, length = 16)
	private ActorType actorType;

	@Column(name = "actor_id", nullable = false, length = 64)
	private String actorId;

	@Enumerated(EnumType.STRING)
	@Column(name = "role_code", nullable = false, length = 32)
	private RoomMemberRole role;

	@Column(name = "display_name", length = 64)
	private String displayName;

	@Column(name = "avatar_image_id", length = 16)
	private String avatarImageId;

	@Column(name = "joined_at", nullable = false)
	private Instant joinedAt;

	protected RoomMemberJpaEntity() {
	}

	RoomMemberJpaEntity(
			Long id,
			Long roomId,
			ActorType actorType,
			String actorId,
			RoomMemberRole role,
			String displayName,
			String avatarImageId,
			Instant joinedAt) {
		this.id = id;
		this.roomId = roomId;
		this.actorType = actorType;
		this.actorId = actorId;
		this.role = role;
		this.displayName = displayName;
		this.avatarImageId = avatarImageId;
		this.joinedAt = joinedAt;
	}

	Long getId() {
		return id;
	}

	Long getRoomId() {
		return roomId;
	}

	ActorType getActorType() {
		return actorType;
	}

	String getActorId() {
		return actorId;
	}

	RoomMemberRole getRole() {
		return role;
	}

	String getDisplayName() {
		return displayName;
	}

	String getAvatarImageId() {
		return avatarImageId;
	}

	Instant getJoinedAt() {
		return joinedAt;
	}
}
