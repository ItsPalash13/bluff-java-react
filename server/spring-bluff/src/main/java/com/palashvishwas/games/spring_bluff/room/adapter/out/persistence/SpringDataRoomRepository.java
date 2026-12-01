package com.palashvishwas.games.spring_bluff.room.adapter.out.persistence;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.palashvishwas.games.spring_bluff.room.domain.model.RoomStatus;

interface SpringDataRoomRepository extends JpaRepository<RoomJpaEntity, Long> {

	boolean existsByCode(String code);

	Optional<RoomJpaEntity> findByCode(String code);

	List<RoomJpaEntity> findByStatus(RoomStatus status);

	@Query("""
			select r from RoomJpaEntity r
			where r.status = :status
			  and exists (
			    select m from RoomMemberJpaEntity m
			    where m.roomId = r.id and m.userId = :userId
			  )
			""")
	List<RoomJpaEntity> findOpenByMemberUserId(@Param("status") RoomStatus status, @Param("userId") Long userId);
}
