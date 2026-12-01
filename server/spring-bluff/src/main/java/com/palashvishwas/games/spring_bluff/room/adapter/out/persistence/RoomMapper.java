package com.palashvishwas.games.spring_bluff.room.adapter.out.persistence;

import com.palashvishwas.games.spring_bluff.room.domain.model.Room;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMember;

final class RoomMapper {

	private RoomMapper() {
	}

	static RoomJpaEntity toEntity(Room room) {
		return new RoomJpaEntity(
				room.getId(),
				room.getCode(),
				room.getName(),
				room.getAdminUserId(),
				room.isLocked(),
				room.getStatus(),
				room.getCreatedAt(),
				room.getUpdatedAt());
	}

	static Room toDomain(RoomJpaEntity entity) {
		return Room.restore(
				entity.getId(),
				entity.getCode(),
				entity.getName(),
				entity.getAdminUserId(),
				entity.isLocked(),
				entity.getStatus(),
				entity.getCreatedAt(),
				entity.getUpdatedAt());
	}

	static RoomMemberJpaEntity toEntity(RoomMember member) {
		return new RoomMemberJpaEntity(
				member.getId(),
				member.getRoomId(),
				member.getUserId(),
				member.getRole(),
				member.getJoinedAt());
	}

	static RoomMember toDomain(RoomMemberJpaEntity entity) {
		return RoomMember.restore(
				entity.getId(),
				entity.getRoomId(),
				entity.getUserId(),
				entity.getRole(),
				entity.getJoinedAt());
	}
}
