package com.palashvishwas.games.spring_bluff.game.adapter.out.timer;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import com.palashvishwas.games.spring_bluff.game.application.port.in.HandleTurnTimeoutUseCase;
import com.palashvishwas.games.spring_bluff.game.application.port.out.GameTurnTimerPort;

import jakarta.annotation.PreDestroy;

/** In-JVM turn deadlines (same single-node pattern as room presence grace). */
@Component
public class ScheduledGameTurnTimer implements GameTurnTimerPort {

	private static final Logger log = LoggerFactory.getLogger(ScheduledGameTurnTimer.class);

	private final HandleTurnTimeoutUseCase timeouts;
	private final ConcurrentHashMap<String, ScheduledFuture<?>> tasks = new ConcurrentHashMap<>();
	private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
		Thread t = new Thread(r, "game-turn-timer");
		t.setDaemon(true);
		return t;
	});

	public ScheduledGameTurnTimer(@Lazy HandleTurnTimeoutUseCase timeouts) {
		this.timeouts = timeouts;
	}

	@Override
	public void schedule(String roomCode, long revision, Instant deadlineAt) {
		String key = normalize(roomCode);
		cancel(key);
		if (deadlineAt == null) {
			return;
		}
		long delayMs = Math.max(0L, Duration.between(Instant.now(), deadlineAt).toMillis());
		ScheduledFuture<?> task = scheduler.schedule(() -> fire(key, revision), delayMs, TimeUnit.MILLISECONDS);
		tasks.put(key, task);
	}

	@Override
	public void cancel(String roomCode) {
		String key = normalize(roomCode);
		ScheduledFuture<?> previous = tasks.remove(key);
		if (previous != null) {
			previous.cancel(false);
		}
	}

	private void fire(String roomCode, long revision) {
		tasks.remove(roomCode);
		try {
			timeouts.handleTurnTimeout(roomCode, revision);
		} catch (RuntimeException ex) {
			log.warn("Turn timeout failed for room {}: {}", roomCode, ex.toString());
		}
	}

	@PreDestroy
	void shutdown() {
		scheduler.shutdownNow();
		tasks.clear();
	}

	private static String normalize(String roomCode) {
		return roomCode.trim().toUpperCase(Locale.ROOT);
	}
}
