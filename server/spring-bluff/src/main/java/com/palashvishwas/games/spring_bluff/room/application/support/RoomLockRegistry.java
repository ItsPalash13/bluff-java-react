package com.palashvishwas.games.spring_bluff.room.application.support;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

import org.springframework.stereotype.Component;

/**
 * Per-room locks for one-instance concurrency (join, leave, presence, lock/unlock).
 * {@link ReentrantLock} so grace-expiry can nest with {@code MemberRemovalService}.
 * Publish domain events only after releasing the lock to avoid deadlock with game listeners.
 */
@Component
public class RoomLockRegistry {

	private final ConcurrentHashMap<Long, ReentrantLock> locks = new ConcurrentHashMap<>();

	public void execute(Long roomId, Runnable action) {
		execute(roomId, () -> {
			action.run();
			return null;
		});
	}

	public <T> T execute(Long roomId, Supplier<T> action) {
		if (roomId == null) {
			throw new IllegalArgumentException("Room id is required");
		}
		ReentrantLock lock = locks.computeIfAbsent(roomId, ignored -> new ReentrantLock());
		lock.lock();
		try {
			return action.get();
		} finally {
			lock.unlock();
		}
	}
}
