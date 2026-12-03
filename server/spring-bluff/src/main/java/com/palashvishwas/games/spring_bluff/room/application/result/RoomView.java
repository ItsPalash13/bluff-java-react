package com.palashvishwas.games.spring_bluff.room.application.result;

import java.util.List;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomStatus;

public record RoomView(
		Long id,
		String code,
		String name,
		Actor admin,
		boolean locked,
		RoomStatus status,
		long revision,
		List<MemberView> members) {

	public static RoomView from(Room room) {
		return new RoomView(
				room.getId(),
				room.getCode(),
				room.getName(),
				room.getAdmin(),
				room.isLocked(),
				room.getStatus(),
				0L,
				List.of());
	}

	public static RoomView from(RoomDetailView detail) {
		return new RoomView(
				detail.id(),
				detail.code(),
				detail.code(),
				detail.admin(),
				detail.locked(),
				detail.status(),
				detail.revision(),
				detail.members());
	}
}
