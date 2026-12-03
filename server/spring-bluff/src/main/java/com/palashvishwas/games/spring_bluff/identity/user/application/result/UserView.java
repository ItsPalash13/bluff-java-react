package com.palashvishwas.games.spring_bluff.identity.user.application.result;

import com.palashvishwas.games.spring_bluff.identity.user.domain.model.User;

public record UserView(Long id, String name, String email) {

	public static UserView from(User user) {
		return new UserView(user.getId(), user.getName(), user.getEmail());
	}
}
