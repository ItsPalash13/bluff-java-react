package com.palashvishwas.games.spring_bluff.room.application.port.out;

import java.util.List;
import java.util.Optional;

import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMember;

public interface RoomMemberRepository {

	RoomMember save(RoomMember member);

	Optional<RoomMember> findByRoomIdAndUserId(Long roomId, Long userId);

	boolean existsByRoomIdAndUserId(Long roomId, Long userId);

	void deleteByRoomIdAndUserId(Long roomId, Long userId);

	List<RoomMember> findByRoomId(Long roomId);

	void deleteByRoomId(Long roomId);
}
