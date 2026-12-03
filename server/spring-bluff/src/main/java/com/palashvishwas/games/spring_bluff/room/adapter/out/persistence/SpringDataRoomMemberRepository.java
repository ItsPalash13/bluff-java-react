package com.palashvishwas.games.spring_bluff.room.adapter.out.persistence;

import java.util.List;
import java.util.Optional;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.jpa.repository.JpaRepository;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.ActorType;

@ConditionalOnProperty(prefix = "bluff.room", name = "store", havingValue = "persistence")
interface SpringDataRoomMemberRepository extends JpaRepository<RoomMemberJpaEntity, Long> {

	Optional<RoomMemberJpaEntity> findByRoomIdAndActorTypeAndActorId(
			Long roomId,
			ActorType actorType,
			String actorId);

	boolean existsByRoomIdAndActorTypeAndActorId(Long roomId, ActorType actorType, String actorId);

	void deleteByRoomIdAndActorTypeAndActorId(Long roomId, ActorType actorType, String actorId);

	List<RoomMemberJpaEntity> findByRoomId(Long roomId);

	void deleteByRoomId(Long roomId);
}
