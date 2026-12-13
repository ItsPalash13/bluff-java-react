package com.palashvishwas.games.spring_bluff.room.adapter.out.timer;

import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import com.palashvishwas.games.spring_bluff.room.application.port.in.ExpireIdleRoomUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomIdleTtlPort;

import jakarta.annotation.PreDestroy;

/**
 * In-JVM idle room TTL (same single-node pattern as turn / presence timers).
 * Each {@link #touch} bumps a generation so a stale fire after renew is ignored.
 */
@Component
public class ScheduledRoomIdleTtl implements RoomIdleTtlPort {

	private static final Logger log = LoggerFactory.getLogger(ScheduledRoomIdleTtl.class);

	private final ExpireIdleRoomUseCase expireIdleRoom;
	private final Duration idleTtl;
	private final ConcurrentHashMap<String, Entry> tasks = new ConcurrentHashMap<>();
	private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
		Thread t = new Thread(r, "room-idle-ttl");
		t.setDaemon(true);
		return t;
	});

	public ScheduledRoomIdleTtl(
			@Lazy ExpireIdleRoomUseCase expireIdleRoom,
			@Value("${bluff.room.idle-ttl:15m}") Duration idleTtl) {
		this.expireIdleRoom = expireIdleRoom;
		this.idleTtl = idleTtl.isNegative() || idleTtl.isZero() ? Duration.ofMinutes(15) : idleTtl;
	}

	@Override
	public void touch(String roomCode) {
		String key = normalize(roomCode);
		if (key == null) {
			return;
		}
		AtomicLong generation = new AtomicLong();
		Entry next = tasks.compute(key, (ignored, previous) -> {
			if (previous != null) {
				previous.task().cancel(false);
				generation.set(previous.generation() + 1);
			} else {
				generation.set(1L);
			}
			long gen = generation.get();
			ScheduledFuture<?> task = scheduler.schedule(
					() -> fire(key, gen),
					idleTtl.toMillis(),
					TimeUnit.MILLISECONDS);
			return new Entry(gen, task);
		});
		log.debug("Room idle TTL touched code={} gen={} ttl={}", key, next.generation(), idleTtl);
	}

	@Override
	public void cancel(String roomCode) {
		String key = normalize(roomCode);
		if (key == null) {
			return;
		}
		Entry previous = tasks.remove(key);
		if (previous != null) {
			previous.task().cancel(false);
		}
	}

	@Override
	public boolean matchesGeneration(String roomCode, long generation) {
		String key = normalize(roomCode);
		if (key == null) {
			return false;
		}
		Entry entry = tasks.get(key);
		return entry != null && entry.generation() == generation;
	}

	private void fire(String roomCode, long generation) {
		Entry entry = tasks.get(roomCode);
		if (entry == null || entry.generation() != generation) {
			return;
		}
		try {
			expireIdleRoom.expire(roomCode, generation);
		} catch (RuntimeException ex) {
			log.warn("Idle TTL expire failed for room {}: {}", roomCode, ex.toString());
		}
	}

	@PreDestroy
	void shutdown() {
		scheduler.shutdownNow();
		tasks.clear();
	}

	Duration idleTtl() {
		return idleTtl;
	}

	private static String normalize(String roomCode) {
		if (roomCode == null || roomCode.isBlank()) {
			return null;
		}
		return roomCode.trim().toLowerCase(Locale.ROOT);
	}

	private record Entry(long generation, ScheduledFuture<?> task) {
	}
}
