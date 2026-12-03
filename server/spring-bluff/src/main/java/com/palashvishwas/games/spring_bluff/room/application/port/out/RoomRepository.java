package com.palashvishwas.games.spring_bluff.room.application.port.out;

import java.util.List;
import java.util.Optional;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;

public interface RoomRepository {

	Room save(Room room);

	Optional<Room> findById(Long id);

	Optional<Room> findByCode(String code);

	boolean existsByCode(String code);

	List<Room> findAllOpen();

	List<Room> findOpenByMember(Actor actor);
}
