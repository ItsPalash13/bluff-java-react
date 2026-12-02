package com.palashvishwas.games.spring_bluff.room.adapter.out.persistence;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.palashvishwas.games.spring_bluff.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomRepository;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomStatus;

@Repository
public class RoomPersistenceAdapter implements RoomRepository {

	private final SpringDataRoomRepository repository;

	RoomPersistenceAdapter(SpringDataRoomRepository repository) {
		this.repository = repository;
	}

	@Override
	public Room save(Room room) {
		return RoomMapper.toDomain(repository.save(RoomMapper.toEntity(room)));
	}

	@Override
	public Optional<Room> findById(Long id) {
		return repository.findById(id).map(RoomMapper::toDomain);
	}

	@Override
	public Optional<Room> findByCode(String code) {
		return repository.findByCode(code).map(RoomMapper::toDomain);
	}

	@Override
	public boolean existsByCode(String code) {
		return repository.existsByCode(code);
	}

	@Override
	public List<Room> findAllOpen() {
		return repository.findByStatus(RoomStatus.OPEN).stream().map(RoomMapper::toDomain).toList();
	}

	@Override
	public List<Room> findOpenByMember(Actor actor) {
		return repository.findOpenByMember(RoomStatus.OPEN, actor.type(), actor.id()).stream()
				.map(RoomMapper::toDomain)
				.toList();
	}
}
