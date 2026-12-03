package com.palashvishwas.games.spring_bluff.identity.user.application.command;

public record CreateUserCommand(String email, String passwordHash, String name) {
}
