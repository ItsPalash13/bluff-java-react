package com.palashvishwas.games.spring_bluff.room.application.command;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;

public record RoomActorCommand(Long roomId, Actor actor, String displayName, String avatarImageId) {

	public RoomActorCommand(Long roomId, Actor actor, String displayName) {
		this(roomId, actor, displayName, null);
	}

	public RoomActorCommand(Long roomId, Actor actor) {
		this(roomId, actor, null, null);
	}
}
