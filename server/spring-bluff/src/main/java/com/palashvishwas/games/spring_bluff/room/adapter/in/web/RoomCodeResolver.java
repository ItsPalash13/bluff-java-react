package com.palashvishwas.games.spring_bluff.room.adapter.in.web;

import java.util.Locale;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.palashvishwas.games.spring_bluff.platform.exception.NotFoundException;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomRepository;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;

@Component
public class RoomCodeResolver {

	private final RoomRepository roomRepository;

	public RoomCodeResolver(RoomRepository roomRepository) {
		this.roomRepository = roomRepository;
	}

	public Long requireRoomId(String roomCode) {
		return findRoom(roomCode)
				.map(Room::getId)
				.orElseThrow(() -> new NotFoundException(
						"No room found with that code. Check the code and try again."));
	}

	public Optional<Long> findRoomId(String roomCode) {
		return findRoom(roomCode).map(Room::getId);
	}

	private Optional<Room> findRoom(String roomCode) {
		if (roomCode == null || roomCode.isBlank()) {
			return Optional.empty();
		}
		return roomRepository.findByCode(roomCode.trim().toLowerCase(Locale.ROOT));
	}
}
