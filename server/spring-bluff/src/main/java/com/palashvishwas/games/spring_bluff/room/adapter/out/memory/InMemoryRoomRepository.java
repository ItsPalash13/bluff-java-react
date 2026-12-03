package com.palashvishwas.games.spring_bluff.room.adapter.out.memory;

import java.util.List;
import java.util.Optional;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomRepository;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomStatus;

@Repository
@ConditionalOnProperty(prefix = "bluff.room", name = "store", havingValue = "memory", matchIfMissing = true)
public class InMemoryRoomRepository implements RoomRepository {

	private final InMemoryRoomStore store;

	InMemoryRoomRepository(InMemoryRoomStore store) {
		this.store = store;
	}

	@Override
	public Room save(Room room) {
		if (room.getStatus() == RoomStatus.DELETED) {
			if (room.getId() != null) {
				store.removeRoom(room.getId());
			}
			return room;
		}
		Room toStore = room;
		if (room.getId() == null) {
			toStore = Room.restore(
					store.nextRoomId(),
					room.getCode(),
					room.getName(),
					room.getAdmin(),
					room.isLocked(),
					room.getStatus(),
					room.getCreatedAt(),
					room.getUpdatedAt());
		}
		store.putRoom(toStore);
		return toStore;
	}

	@Override
	public Optional<Room> findById(Long id) {
		return store.findRoomById(id);
	}

	@Override
	public Optional<Room> findByCode(String code) {
		return store.findRoomByCode(code);
	}

	@Override
	public boolean existsByCode(String code) {
		return store.existsByCode(code);
	}

	@Override
	public List<Room> findAllOpen() {
		return store.findAllOpen();
	}

	@Override
	public List<Room> findOpenByMember(Actor actor) {
		return store.findOpenByMember(actor);
	}
}
