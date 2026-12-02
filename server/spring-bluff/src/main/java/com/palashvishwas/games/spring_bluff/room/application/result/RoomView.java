package com.palashvishwas.games.spring_bluff.room.application.result;

import com.palashvishwas.games.spring_bluff.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomStatus;

public record RoomView(
		Long id,
		String code,
		String name,
		Actor admin,
		boolean locked,
		RoomStatus status) {

	public static RoomView from(Room room) {
		return new RoomView(
				room.getId(),
				room.getCode(),
				room.getName(),
				room.getAdmin(),
				room.isLocked(),
				room.getStatus());
	}
}
