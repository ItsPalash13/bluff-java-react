package com.palashvishwas.games.spring_bluff.chat.application.command;

public record PostSystemChatMessageCommand(String roomCode, String text) {
}
