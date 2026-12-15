package com.palashvishwas.games.spring_bluff.room.application.command;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;

public record CreateRoomCommand(Actor actor, String displayName, String avatarImageId) {

	public CreateRoomCommand(Actor actor, String displayName) {
		this(actor, displayName, null);
	}

	public CreateRoomCommand(Actor actor) {
		this(actor, null, null);
	}
}
