package com.palashvishwas.games.spring_bluff.auth.application.port.out;

public interface PasswordHasher {

	String hash(String rawPassword);
}
