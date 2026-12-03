package com.palashvishwas.games.spring_bluff.auth.authentication.adapter.in.web.mapper;

import org.springframework.stereotype.Component;

import com.palashvishwas.games.spring_bluff.auth.authentication.adapter.in.web.response.RegisterResponse;
import com.palashvishwas.games.spring_bluff.auth.authentication.adapter.in.web.response.SessionResponse;
import com.palashvishwas.games.spring_bluff.auth.authentication.application.result.SessionView;
import com.palashvishwas.games.spring_bluff.identity.user.application.result.UserView;

@Component
public class AuthMapper {

	public RegisterResponse toRegisterResponse(UserView user) {
		return new RegisterResponse(user.id(), user.name(), user.email());
	}

	public SessionResponse toSessionResponse(SessionView session) {
		UserView user = session.user();
		return new SessionResponse(user.id(), user.name(), user.email());
	}
}
