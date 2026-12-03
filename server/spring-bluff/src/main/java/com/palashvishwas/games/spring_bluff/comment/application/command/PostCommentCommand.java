package com.palashvishwas.games.spring_bluff.comment.application.command;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;

public record PostCommentCommand(Long roomId, String roomCode, Actor actor, String text) {
}
