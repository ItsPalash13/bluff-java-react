package com.palashvishwas.games.spring_bluff.room.application.result;

import java.time.Instant;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMemberRole;

public record MemberView(
		Actor actor,
		String displayName,
		RoomMemberRole role,
		boolean online,
		Instant joinedAt) {
}
