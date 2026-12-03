package com.palashvishwas.games.spring_bluff.identity.user.application.result;

public record UserCredentials(Long userId, String email, String passwordHash) {
}
