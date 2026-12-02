package com.palashvishwas.games.spring_bluff.room.adapter.out.persistence;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.palashvishwas.games.spring_bluff.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomMemberRepository;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMember;

@Repository
public class RoomMemberPersistenceAdapter implements RoomMemberRepository {

	private final SpringDataRoomMemberRepository repository;

	RoomMemberPersistenceAdapter(SpringDataRoomMemberRepository repository) {
		this.repository = repository;
	}

	@Override
	public RoomMember save(RoomMember member) {
		return RoomMapper.toDomain(repository.save(RoomMapper.toEntity(member)));
	}

	@Override
	public Optional<RoomMember> findByRoomIdAndActor(Long roomId, Actor actor) {
		return repository.findByRoomIdAndActorTypeAndActorId(roomId, actor.type(), actor.id())
				.map(RoomMapper::toDomain);
	}

	@Override
	public boolean existsByRoomIdAndActor(Long roomId, Actor actor) {
		return repository.existsByRoomIdAndActorTypeAndActorId(roomId, actor.type(), actor.id());
	}

	@Override
	public void deleteByRoomIdAndActor(Long roomId, Actor actor) {
		repository.deleteByRoomIdAndActorTypeAndActorId(roomId, actor.type(), actor.id());
	}

	@Override
	public List<RoomMember> findByRoomId(Long roomId) {
		return repository.findByRoomId(roomId).stream().map(RoomMapper::toDomain).toList();
	}

	@Override
	public void deleteByRoomId(Long roomId) {
		repository.deleteByRoomId(roomId);
	}
}
