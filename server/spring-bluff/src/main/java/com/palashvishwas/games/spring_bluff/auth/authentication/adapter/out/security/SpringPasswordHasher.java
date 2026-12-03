package com.palashvishwas.games.spring_bluff.auth.authentication.adapter.out.security;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.palashvishwas.games.spring_bluff.auth.authentication.application.port.out.PasswordHasher;

@Component
public class SpringPasswordHasher implements PasswordHasher {

	private final PasswordEncoder passwordEncoder;

	public SpringPasswordHasher(PasswordEncoder passwordEncoder) {
		this.passwordEncoder = passwordEncoder;
	}

	@Override
	public String hash(String rawPassword) {
		return passwordEncoder.encode(rawPassword);
	}
}
