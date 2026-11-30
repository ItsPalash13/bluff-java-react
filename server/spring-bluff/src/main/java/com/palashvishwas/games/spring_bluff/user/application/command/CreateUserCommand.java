package com.palashvishwas.games.spring_bluff.user.application.command;

public record CreateUserCommand(String email, String passwordHash, String name) {
}
