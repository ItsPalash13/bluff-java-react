package com.palashvishwas.games.spring_bluff.identity.user.domain.model;

import java.util.Locale;

import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

/**
 * Person who can sign up and sign in. Identity is the email.
 * Password is stored only as a hash; this type never hashes or checks it.
 */
public class User {

	private final Long id;
	private final String email;
	private final String passwordHash;
	private final String name;

	private User(Long id, String email, String passwordHash, String name) {
		this.id = id;
		this.email = email;
		this.passwordHash = passwordHash;
		this.name = name;
	}

	public static User register(String email, String passwordHash, String name) {
		requireText(email, "Email is required");
		requireText(passwordHash, "Password is required");
		requireText(name, "Name is required");
		return new User(null, normalizeEmail(email), passwordHash, name.trim());
	}

	public static User restore(Long id, String email, String passwordHash, String name) {
		return new User(id, email, passwordHash, name);
	}

	public static String normalizeEmail(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}

	private static void requireText(String value, String message) {
		if (value == null || value.isBlank()) {
			throw new ValidationException(message);
		}
	}

	public Long getId() {
		return id;
	}

	public String getEmail() {
		return email;
	}

	public String getPasswordHash() {
		return passwordHash;
	}

	public String getName() {
		return name;
	}
}
