package com.palashvishwas.games.spring_bluff.room.application.result;

import com.palashvishwas.games.spring_bluff.room.domain.model.Room;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomStatus;

public record RoomView(
		Long id,
		String code,
		String name,
		Long adminUserId,
		boolean locked,
		RoomStatus status) {

	public static RoomView from(Room room) {
		return new RoomView(
				room.getId(),
				room.getCode(),
				room.getName(),
				room.getAdminUserId(),
				room.isLocked(),
				room.getStatus());
	}
}
