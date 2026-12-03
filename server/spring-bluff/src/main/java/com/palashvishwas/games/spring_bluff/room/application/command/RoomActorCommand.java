package com.palashvishwas.games.spring_bluff.room.application.command;

import com.palashvishwas.games.spring_bluff.actor.domain.Actor;

public record RoomActorCommand(Long roomId, Actor actor, String displayName) {

	public RoomActorCommand(Long roomId, Actor actor) {
		this(roomId, actor, null);
	}
}
