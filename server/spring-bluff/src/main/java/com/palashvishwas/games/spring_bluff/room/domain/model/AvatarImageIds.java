package com.palashvishwas.games.spring_bluff.room.domain.model;

import java.util.Set;

import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

/** Allowed Pixel-Art avatar image ids (files under Themes/Pixel-Art/avatars). */
public final class AvatarImageIds {

	private static final Set<String> ALLOWED = Set.of(
			"01", "02", "03", "04", "05", "06", "07", "08", "09", "10");

	private AvatarImageIds() {
	}

	public static String normalize(String avatarImageId) {
		if (avatarImageId == null || avatarImageId.isBlank()) {
			return null;
		}
		String id = avatarImageId.trim();
		if (!ALLOWED.contains(id)) {
			throw new ValidationException("Unknown avatar image id");
		}
		return id;
	}
}
