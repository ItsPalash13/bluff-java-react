package com.palashvishwas.games.spring_bluff.room.adapter.out.persistence;

import java.time.Instant;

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
@Table(name = "room_members", uniqueConstraints = @UniqueConstraint(columnNames = { "room_id", "user_id" }))
public class RoomMemberJpaEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "room_id", nullable = false)
	private Long roomId;

	@Column(name = "user_id", nullable = false)
	private Long userId;

	@Enumerated(EnumType.STRING)
	@Column(name = "role_code", nullable = false, length = 32)
	private RoomMemberRole role;

	@Column(name = "joined_at", nullable = false)
	private Instant joinedAt;

	protected RoomMemberJpaEntity() {
	}

	RoomMemberJpaEntity(Long id, Long roomId, Long userId, RoomMemberRole role, Instant joinedAt) {
		this.id = id;
		this.roomId = roomId;
		this.userId = userId;
		this.role = role;
		this.joinedAt = joinedAt;
	}

	Long getId() {
		return id;
	}

	Long getRoomId() {
		return roomId;
	}

	Long getUserId() {
		return userId;
	}

	RoomMemberRole getRole() {
		return role;
	}

	Instant getJoinedAt() {
		return joinedAt;
	}
}
