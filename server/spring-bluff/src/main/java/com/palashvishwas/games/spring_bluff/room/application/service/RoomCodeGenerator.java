package com.palashvishwas.games.spring_bluff.room.application.service;

import java.security.SecureRandom;

import org.springframework.stereotype.Component;

@Component
public class RoomCodeGenerator {

	private static final char[] ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();
	private final SecureRandom random = new SecureRandom();

	public String next() {
		char[] code = new char[6];
		for (int i = 0; i < code.length; i++) {
			code[i] = ALPHABET[random.nextInt(ALPHABET.length)];
		}
		return new String(code);
	}
}
