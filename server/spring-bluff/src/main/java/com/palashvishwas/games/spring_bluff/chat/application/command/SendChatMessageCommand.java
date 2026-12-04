package com.palashvishwas.games.spring_bluff.chat.application.command;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;

public record SendChatMessageCommand(Long roomId, String roomCode, Actor actor, String text) {
}
