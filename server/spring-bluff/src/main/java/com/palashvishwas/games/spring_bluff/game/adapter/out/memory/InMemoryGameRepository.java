package com.palashvishwas.games.spring_bluff.game.adapter.out.memory;

import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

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
		Game stored = game.getId() == null ? game.withId(idSeq.getAndIncrement()) : game;
		byRoomCode.put(key(stored.getRoomCode()), stored);
		return stored;
	}

	@Override
	public Optional<Game> findByRoomCode(String roomCode) {
		return Optional.ofNullable(byRoomCode.get(key(roomCode)));
	}

	@Override
	public void deleteByRoomCode(String roomCode) {
		byRoomCode.remove(key(roomCode));
	}

	private static String key(String roomCode) {
		return roomCode.trim().toUpperCase(Locale.ROOT);
	}
}
