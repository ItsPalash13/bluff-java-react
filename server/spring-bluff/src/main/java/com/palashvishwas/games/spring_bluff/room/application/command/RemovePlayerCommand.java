package com.palashvishwas.games.spring_bluff.room.application.command;

public record RemovePlayerCommand(Long roomId, Long actorUserId, Long targetUserId) {
}
