package com.palashvishwas.games.spring_bluff.room.domain.model;

import java.time.Instant;

import com.palashvishwas.games.spring_bluff.platform.exception.ConflictException;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

public class Room {

	private final Long id;
	private final String code;
	private final String name;
	private final Long adminUserId;
	private final boolean locked;
	private final RoomStatus status;
	private final Instant createdAt;
	private final Instant updatedAt;

	private Room(
			Long id,
			String code,
			String name,
			Long adminUserId,
			boolean locked,
			RoomStatus status,
			Instant createdAt,
			Instant updatedAt) {
		this.id = id;
		this.code = code;
		this.name = name;
		this.adminUserId = adminUserId;
		this.locked = locked;
		this.status = status;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
	}

	public static Room create(String code, Long adminUserId) {
		requireText(code, "Room code is required");
		if (adminUserId == null) {
			throw new ValidationException("Admin user is required");
		}
		String normalizedCode = code.trim().toUpperCase();
		Instant now = Instant.now();
		return new Room(null, normalizedCode, normalizedCode, adminUserId, false, RoomStatus.OPEN, now, now);
	}

	public static Room restore(
			Long id,
			String code,
			String name,
			Long adminUserId,
			boolean locked,
			RoomStatus status,
			Instant createdAt,
			Instant updatedAt) {
		return new Room(id, code, name, adminUserId, locked, status, createdAt, updatedAt);
	}

	public Room lock() {
		ensureOpen();
		if (locked) {
			return this;
		}
		return new Room(id, code, name, adminUserId, true, status, createdAt, Instant.now());
	}

	public Room unlock() {
		ensureOpen();
		if (!locked) {
			return this;
		}
		return new Room(id, code, name, adminUserId, false, status, createdAt, Instant.now());
	}

	public Room markDeleted() {
		if (status == RoomStatus.DELETED) {
			return this;
		}
		return new Room(id, code, name, adminUserId, locked, RoomStatus.DELETED, createdAt, Instant.now());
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

	public Long getAdminUserId() {
		return adminUserId;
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
