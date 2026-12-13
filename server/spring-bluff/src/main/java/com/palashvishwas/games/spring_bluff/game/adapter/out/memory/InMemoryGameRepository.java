package com.palashvishwas.games.spring_bluff.game.adapter.out.memory;

import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import org.springframework.stereotype.Component;

import com.palashvishwas.games.spring_bluff.game.application.port.out.GameRepository;
import com.palashvishwas.games.spring_bluff.game.domain.model.Game;

/** Games live only as long as the server process (like room presence). */
@Component
public class InMemoryGameRepository implements GameRepository {

	private final AtomicLong idSeq = new AtomicLong(1);
	private final ConcurrentHashMap<String, Game> byRoomCode = new ConcurrentHashMap<>();

	@Override
	public Game save(Game game) {
		Game stored = withId(game);
		byRoomCode.put(key(stored.getRoomCode()), stored);
		return stored;
	}

	@Override
	public Optional<Game> saveIfNoActive(Game game) {
		AtomicReference<Game> saved = new AtomicReference<>();
		byRoomCode.compute(key(game.getRoomCode()), (ignored, existing) -> {
			if (existing != null && existing.isInProgress()) {
				return existing;
			}
			Game stored = withId(game);
			saved.set(stored);
			return stored;
		});
		return Optional.ofNullable(saved.get());
	}

	@Override
	public Optional<Game> findByRoomCode(String roomCode) {
		return Optional.ofNullable(byRoomCode.get(key(roomCode)));
	}

	@Override
	public boolean hasInProgressGame(Long roomId) {
		if (roomId == null) {
			return false;
		}
		return byRoomCode.values().stream()
				.anyMatch(game -> roomId.equals(game.getRoomId()) && game.isInProgress());
	}

	@Override
	public void deleteByRoomCode(String roomCode) {
		byRoomCode.remove(key(roomCode));
	}

	private Game withId(Game game) {
		return game.getId() == null ? game.withId(idSeq.getAndIncrement()) : game;
	}

	private static String key(String roomCode) {
		return roomCode.trim().toLowerCase(Locale.ROOT);
	}
}
