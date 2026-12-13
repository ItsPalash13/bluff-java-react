package com.palashvishwas.games.spring_bluff.room.domain.model;

import java.time.Instant;
import java.util.Locale;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;
import com.palashvishwas.games.spring_bluff.room.domain.model.states.RoomState;
import com.palashvishwas.games.spring_bluff.room.domain.model.states.RoomStates;

/**
 * Room aggregate. Lifecycle and join rules live in {@link RoomState}
 * (open unlocked / open locked / closed / deleted).
 */
public class Room {

	/** Seats for players (room admin counts as a player; spectators do not). */
	public static final int MAX_PLAYERS = 4;

	private final Long id;
	private final String code;
	private final String name;
	private final Actor admin;
	private final RoomState state;
	private final Instant createdAt;
	private final Instant updatedAt;

	private Room(
			Long id,
			String code,
			String name,
			Actor admin,
			RoomState state,
			Instant createdAt,
			Instant updatedAt) {
		this.id = id;
		this.code = code;
		this.name = name;
		this.admin = admin;
		this.state = state;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
	}

	public static Room create(String code, Actor admin) {
		requireText(code, "Room code is required");
		if (admin == null) {
			throw new ValidationException("Admin actor is required");
		}
		String normalizedCode = code.trim().toLowerCase(Locale.ROOT);
		Instant now = Instant.now();
		return new Room(null, normalizedCode, normalizedCode, admin, RoomStates.openUnlocked(), now, now);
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
		return new Room(id, code, name, admin, RoomStates.of(status, locked), createdAt, updatedAt);
	}

	public Room lock() {
		return state.lock(this);
	}

	public Room unlock() {
		return state.unlock(this);
	}

	public Room close() {
		return state.close(this);
	}

	public Room markDeleted() {
		return state.delete(this);
	}

	public void ensureJoinable() {
		state.ensureJoinable(this);
	}

	public Room withAdmin(Actor newAdmin) {
		if (newAdmin == null) {
			throw new ValidationException("Admin actor is required");
		}
		if (newAdmin.equals(admin)) {
			return this;
		}
		return new Room(id, code, name, newAdmin, state, createdAt, Instant.now());
	}

	/** Used by state transitions; bumps {@code updatedAt}. */
	public Room withState(RoomState newState) {
		if (newState == null) {
			throw new ValidationException("Room state is required");
		}
		if (newState == state) {
			return this;
		}
		return new Room(id, code, name, admin, newState, createdAt, Instant.now());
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
		return state.locked();
	}

	public RoomStatus getStatus() {
		return state.status();
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}
}
