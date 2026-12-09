package com.palashvishwas.games.spring_bluff.room.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.AnonymousActor;
import com.palashvishwas.games.spring_bluff.platform.exception.ConflictException;

class RoomStateTest {

	private final Actor admin = AnonymousActor.of("admin-1");

	@Test
	void createStartsOpenUnlocked() {
		Room room = Room.create("ABCD12", admin);
		assertThat(room.getStatus()).isEqualTo(RoomStatus.OPEN);
		assertThat(room.isLocked()).isFalse();
	}

	@Test
	void lockAndUnlockToggleWithinOpen() {
		Room locked = Room.create("ABCD12", admin).lock();
		assertThat(locked.isLocked()).isTrue();
		assertThat(locked.getStatus()).isEqualTo(RoomStatus.OPEN);

		Room unlocked = locked.unlock();
		assertThat(unlocked.isLocked()).isFalse();
		assertThat(unlocked.getStatus()).isEqualTo(RoomStatus.OPEN);
	}

	@Test
	void lockedRoomRejectsJoin() {
		Room locked = Room.create("ABCD12", admin).lock();
		assertThatThrownBy(locked::ensureJoinable)
				.isInstanceOf(ConflictException.class)
				.hasMessageContaining("locked");
	}

	@Test
	void deleteIsTerminal() {
		Room deleted = Room.create("ABCD12", admin).lock().markDeleted();
		assertThat(deleted.getStatus()).isEqualTo(RoomStatus.DELETED);
		assertThat(deleted.isLocked()).isFalse();
		assertThatThrownBy(deleted::lock).isInstanceOf(ConflictException.class);
		assertThatThrownBy(deleted::ensureJoinable).isInstanceOf(ConflictException.class);
		assertThat(deleted.markDeleted()).isSameAs(deleted);
	}

	@Test
	void closeThenDelete() {
		Room closed = Room.create("ABCD12", admin).close();
		assertThat(closed.getStatus()).isEqualTo(RoomStatus.CLOSED);
		assertThatThrownBy(closed::lock).isInstanceOf(ConflictException.class);
		assertThat(closed.markDeleted().getStatus()).isEqualTo(RoomStatus.DELETED);
	}

	@Test
	void restoreMapsStatusAndLockedToState() {
		Instant now = Instant.now();
		Room openLocked = Room.restore(1L, "ABCD12", "ABCD12", admin, true, RoomStatus.OPEN, now, now);
		assertThat(openLocked.isLocked()).isTrue();
		assertThat(openLocked.unlock().isLocked()).isFalse();

		Room deleted = Room.restore(2L, "EFGH34", "EFGH34", admin, false, RoomStatus.DELETED, now, now);
		assertThat(deleted.getStatus()).isEqualTo(RoomStatus.DELETED);
		assertThatThrownBy(deleted::unlock).isInstanceOf(ConflictException.class);
	}
}
