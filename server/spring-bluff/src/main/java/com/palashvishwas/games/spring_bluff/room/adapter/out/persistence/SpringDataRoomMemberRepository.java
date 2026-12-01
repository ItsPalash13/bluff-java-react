package com.palashvishwas.games.spring_bluff.room.adapter.out.persistence;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

interface SpringDataRoomMemberRepository extends JpaRepository<RoomMemberJpaEntity, Long> {

	Optional<RoomMemberJpaEntity> findByRoomIdAndUserId(Long roomId, Long userId);

	boolean existsByRoomIdAndUserId(Long roomId, Long userId);

	void deleteByRoomIdAndUserId(Long roomId, Long userId);

	List<RoomMemberJpaEntity> findByRoomId(Long roomId);

	void deleteByRoomId(Long roomId);
}
