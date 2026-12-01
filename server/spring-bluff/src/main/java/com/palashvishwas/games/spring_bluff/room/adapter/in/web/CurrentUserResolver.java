package com.palashvishwas.games.spring_bluff.room.adapter.in.web;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import com.palashvishwas.games.spring_bluff.platform.exception.UnauthorizedException;
import com.palashvishwas.games.spring_bluff.user.application.port.in.UserQuery;
import com.palashvishwas.games.spring_bluff.user.application.result.UserView;

@Component
public class CurrentUserResolver {

	private final UserQuery userQuery;

	public CurrentUserResolver(UserQuery userQuery) {
		this.userQuery = userQuery;
	}

	public Long requireUserId(Authentication authentication) {
		if (authentication == null || authentication.getName() == null) {
			throw new UnauthorizedException("Not authenticated");
		}
		UserView user = userQuery.findByEmail(authentication.getName())
				.orElseThrow(() -> new UnauthorizedException("Not authenticated"));
		return user.id();
	}
}
