package com.palashvishwas.games.spring_bluff.room.adapter.out.persistence;

import java.time.Instant;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.ActorType;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "rooms")
public class RoomJpaEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 16)
	private String code;

	@Column(nullable = false)
	private String name;

	@Enumerated(EnumType.STRING)
	@Column(name = "admin_actor_type", nullable = false, length = 16)
	private ActorType adminActorType;

	@Column(name = "admin_actor_id", nullable = false, length = 64)
	private String adminActorId;

	@Column(nullable = false)
	private boolean locked;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private RoomStatus status;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected RoomJpaEntity() {
	}

	RoomJpaEntity(
			Long id,
			String code,
			String name,
			ActorType adminActorType,
			String adminActorId,
			boolean locked,
			RoomStatus status,
			Instant createdAt,
			Instant updatedAt) {
		this.id = id;
		this.code = code;
		this.name = name;
		this.adminActorType = adminActorType;
		this.adminActorId = adminActorId;
		this.locked = locked;
		this.status = status;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
	}

	Long getId() {
		return id;
	}

	String getCode() {
		return code;
	}

	String getName() {
		return name;
	}

	ActorType getAdminActorType() {
		return adminActorType;
	}

	String getAdminActorId() {
		return adminActorId;
	}

	boolean isLocked() {
		return locked;
	}

	RoomStatus getStatus() {
		return status;
	}

	Instant getCreatedAt() {
		return createdAt;
	}

	Instant getUpdatedAt() {
		return updatedAt;
	}
}
