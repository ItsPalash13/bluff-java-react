package com.palashvishwas.games.spring_bluff.room.domain.model;

import java.time.Instant;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.ConflictException;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

public class Room {

	/** Seats for players (room admin counts as a player; spectators do not). */
	public static final int MAX_PLAYERS = 4;

	private final Long id;
	private final String code;
	private final String name;
	private final Actor admin;
	private final boolean locked;
	private final RoomStatus status;
	private final Instant createdAt;
	private final Instant updatedAt;

	private Room(
			Long id,
			String code,
			String name,
			Actor admin,
			boolean locked,
			RoomStatus status,
			Instant createdAt,
			Instant updatedAt) {
		this.id = id;
		this.code = code;
		this.name = name;
		this.admin = admin;
		this.locked = locked;
		this.status = status;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
	}

	public static Room create(String code, Actor admin) {
		requireText(code, "Room code is required");
		if (admin == null) {
			throw new ValidationException("Admin actor is required");
		}
		String normalizedCode = code.trim().toUpperCase();
		Instant now = Instant.now();
		return new Room(null, normalizedCode, normalizedCode, admin, false, RoomStatus.OPEN, now, now);
	}

	public static Room restore(
			Long id,
			String code,
			String name,
			Actor admin,
			boolean locked,
			RoomStatus status,
			Instant createdAt,
			Instant updatedAt) {
		return new Room(id, code, name, admin, locked, status, createdAt, updatedAt);
	}

	public Room lock() {
		ensureOpen();
		if (locked) {
			return this;
		}
		return new Room(id, code, name, admin, true, status, createdAt, Instant.now());
	}

	public Room unlock() {
		ensureOpen();
		if (!locked) {
			return this;
		}
		return new Room(id, code, name, admin, false, status, createdAt, Instant.now());
	}

	public Room markDeleted() {
		if (status == RoomStatus.DELETED) {
			return this;
		}
		return new Room(id, code, name, admin, locked, RoomStatus.DELETED, createdAt, Instant.now());
	}

	public Room withAdmin(Actor newAdmin) {
		if (newAdmin == null) {
			throw new ValidationException("Admin actor is required");
		}
		if (newAdmin.equals(admin)) {
			return this;
		}
		return new Room(id, code, name, newAdmin, locked, status, createdAt, Instant.now());
	}

	public void ensureJoinable() {
		ensureOpen();
		if (locked) {
			throw new ConflictException("Room is locked");
		}
	}

	private void ensureOpen() {
		if (status != RoomStatus.OPEN) {
			throw new ConflictException("Room is not open");
		}
	}

	private static void requireText(String value, String message) {
		if (value == null || value.isBlank()) {
			throw new ValidationException(message);
		}
	}

	public Long getId() {
		return id;
	}

	public String getCode() {
		return code;
	}

	public String getName() {
		return name;
	}

	public Actor getAdmin() {
		return admin;
	}

	public boolean isLocked() {
		return locked;
	}

	public RoomStatus getStatus() {
		return status;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}
}
