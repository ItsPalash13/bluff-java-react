package com.palashvishwas.games.spring_bluff.room.adapter.out.redis;

import java.util.List;
import java.util.Optional;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomMemberRepository;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMember;

@Repository
@ConditionalOnProperty(prefix = "bluff.room", name = "store", havingValue = "redis")
public class RedisRoomMemberRepository implements RoomMemberRepository {

	private final RedisRoomStore store;

	RedisRoomMemberRepository(RedisRoomStore store) {
		this.store = store;
	}

	@Override
	public RoomMember save(RoomMember member) {
		return store.saveMember(member);
	}

	@Override
	public RoomMember insert(RoomMember member) {
		return store.insertMember(member);
	}

	@Override
	public Optional<RoomMember> findByRoomIdAndActor(Long roomId, Actor actor) {
		return store.findMember(roomId, actor);
	}

	@Override
	public boolean existsByRoomIdAndActor(Long roomId, Actor actor) {
		return store.memberExists(roomId, actor);
	}

	@Override
	public void deleteByRoomIdAndActor(Long roomId, Actor actor) {
		store.deleteMember(roomId, actor);
	}

	@Override
	public List<RoomMember> findByRoomId(Long roomId) {
		return store.findMembers(roomId);
	}

	@Override
	public void deleteByRoomId(Long roomId) {
		store.deleteMembers(roomId);
	}
}
