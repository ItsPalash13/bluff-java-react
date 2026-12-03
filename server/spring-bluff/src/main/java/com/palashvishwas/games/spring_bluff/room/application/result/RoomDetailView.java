package com.palashvishwas.games.spring_bluff.room.application.result;

import java.util.List;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomStatus;

public record RoomDetailView(
		Long id,
		String code,
		Actor admin,
		boolean locked,
		RoomStatus status,
		long revision,
		List<MemberView> members) {
}
