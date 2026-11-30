package com.palashvishwas.games.spring_bluff.user.application.result;

public record UserCredentials(Long userId, String email, String passwordHash) {
}
