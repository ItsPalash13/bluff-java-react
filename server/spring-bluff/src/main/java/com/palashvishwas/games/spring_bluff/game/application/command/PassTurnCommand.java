package com.palashvishwas.games.spring_bluff.game.application.command;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;

public record PassTurnCommand(String roomCode, Actor actor) {
}
