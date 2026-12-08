package com.palashvishwas.games.spring_bluff.room.application.port.out;

import java.util.List;
import java.util.Optional;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMember;

public interface RoomMemberRepository {

	RoomMember save(RoomMember member);

	/**
	 * Creates a membership only if the actor is not already in the room.
	 * @throws com.palashvishwas.games.spring_bluff.platform.exception.ConflictException if already a member
	 */
	RoomMember insert(RoomMember member);

	Optional<RoomMember> findByRoomIdAndActor(Long roomId, Actor actor);

	boolean existsByRoomIdAndActor(Long roomId, Actor actor);

	void deleteByRoomIdAndActor(Long roomId, Actor actor);

	List<RoomMember> findByRoomId(Long roomId);

	void deleteByRoomId(Long roomId);
}
