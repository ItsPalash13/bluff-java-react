package com.palashvishwas.games.spring_bluff.feed.application.command;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;

public record PostSystemFeedItemCommand(String roomCode, String text, Actor actor, String displayName) {

	public PostSystemFeedItemCommand(String roomCode, String text) {
		this(roomCode, text, null, null);
	}
}
