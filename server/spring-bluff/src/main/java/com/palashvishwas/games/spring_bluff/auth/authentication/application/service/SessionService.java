package com.palashvishwas.games.spring_bluff.auth.authentication.application.service;

import org.springframework.stereotype.Service;

import com.palashvishwas.games.spring_bluff.auth.authentication.application.port.in.SessionUseCase;
import com.palashvishwas.games.spring_bluff.auth.authentication.application.result.SessionView;
import com.palashvishwas.games.spring_bluff.platform.exception.UnauthorizedException;
import com.palashvishwas.games.spring_bluff.identity.user.application.port.in.UserQuery;
import com.palashvishwas.games.spring_bluff.identity.user.application.result.UserView;

@Service
public class SessionService implements SessionUseCase {

	private final UserQuery userQuery;

	public SessionService(UserQuery userQuery) {
		this.userQuery = userQuery;
	}

	@Override
	public SessionView session(String email) {
		UserView user = userQuery.findByEmail(email)
				.orElseThrow(() -> new UnauthorizedException("Not authenticated"));
		return new SessionView(user);
	}
}
