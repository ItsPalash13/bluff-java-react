package com.palashvishwas.games.spring_bluff.room.application.command;

import com.palashvishwas.games.spring_bluff.actor.domain.Actor;

public record CreateRoomCommand(Actor actor, String displayName) {

	public CreateRoomCommand(Actor actor) {
		this(actor, null);
	}
}
