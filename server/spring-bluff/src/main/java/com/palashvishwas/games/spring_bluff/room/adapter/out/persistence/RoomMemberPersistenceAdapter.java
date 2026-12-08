package com.palashvishwas.games.spring_bluff.room.adapter.out.persistence;

import java.util.List;
import java.util.Optional;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.ConflictException;
import com.palashvishwas.games.spring_bluff.room.adapter.out.support.LocalPresenceIndex;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomMemberRepository;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMember;

@Repository
@ConditionalOnProperty(prefix = "bluff.room", name = "store", havingValue = "persistence")
public class RoomMemberPersistenceAdapter implements RoomMemberRepository {

	private final SpringDataRoomMemberRepository repository;
	private final LocalPresenceIndex presence;

	RoomMemberPersistenceAdapter(SpringDataRoomMemberRepository repository, LocalPresenceIndex presence) {
		this.repository = repository;
		this.presence = presence;
	}

	@Override
	public RoomMember save(RoomMember member) {
		return RoomMapper.toDomain(repository.save(RoomMapper.toEntity(member)));
	}

	@Override
	public RoomMember insert(RoomMember member) {
		if (existsByRoomIdAndActor(member.getRoomId(), member.getActor())) {
			throw new ConflictException("Already in this room");
		}
		try {
			return save(member);
		} catch (DataIntegrityViolationException ex) {
			throw new ConflictException("Already in this room");
		}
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
		presence.clearMember(roomId, actor);
	}

	@Override
	public List<RoomMember> findByRoomId(Long roomId) {
		return repository.findByRoomId(roomId).stream().map(RoomMapper::toDomain).toList();
	}

	@Override
	public void deleteByRoomId(Long roomId) {
		repository.deleteByRoomId(roomId);
		presence.clearRoom(roomId);
	}
}
