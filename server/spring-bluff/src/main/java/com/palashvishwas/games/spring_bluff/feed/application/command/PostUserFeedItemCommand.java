package com.palashvishwas.games.spring_bluff.feed.application.command;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;

public record PostUserFeedItemCommand(Long roomId, String roomCode, Actor actor, String text) {
}
