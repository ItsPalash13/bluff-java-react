package com.palashvishwas.games.spring_bluff.authentication.application.port.out;

public interface PasswordHasher {

	String hash(String rawPassword);
}
