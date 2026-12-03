package com.palashvishwas.games.spring_bluff.room.application.command;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;

public record RemovePlayerCommand(Long roomId, Actor actor, Actor target) {
}
