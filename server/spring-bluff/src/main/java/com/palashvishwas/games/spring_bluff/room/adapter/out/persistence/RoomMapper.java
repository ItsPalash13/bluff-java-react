package com.palashvishwas.games.spring_bluff.room.adapter.out.persistence;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMember;

final class RoomMapper {

	private RoomMapper() {
	}

	static RoomJpaEntity toEntity(Room room) {
		Actor admin = room.getAdmin();
		return new RoomJpaEntity(
				room.getId(),
				room.getCode(),
				room.getName(),
				admin.type(),
				admin.id(),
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
				Actor.of(entity.getAdminActorType(), entity.getAdminActorId()),
				entity.isLocked(),
				entity.getStatus(),
				entity.getCreatedAt(),
				entity.getUpdatedAt());
	}

	static RoomMemberJpaEntity toEntity(RoomMember member) {
		Actor actor = member.getActor();
		return new RoomMemberJpaEntity(
				member.getId(),
				member.getRoomId(),
				actor.type(),
				actor.id(),
				member.getRole(),
				member.getDisplayName(),
				member.getAvatarImageId(),
				member.getJoinedAt());
	}

	static RoomMember toDomain(RoomMemberJpaEntity entity) {
		return RoomMember.restore(
				entity.getId(),
				entity.getRoomId(),
				Actor.of(entity.getActorType(), entity.getActorId()),
				entity.getRole(),
				entity.getDisplayName(),
				entity.getAvatarImageId(),
				entity.getJoinedAt());
	}
}
