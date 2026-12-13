package com.palashvishwas.games.spring_bluff.game.application.command;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;

public record ChallengeCommand(String roomCode, Actor actor) {
}
