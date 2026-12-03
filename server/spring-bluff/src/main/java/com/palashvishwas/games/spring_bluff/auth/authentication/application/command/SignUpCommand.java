package com.palashvishwas.games.spring_bluff.auth.authentication.application.command;

public record SignUpCommand(String name, String email, String password) {
}
