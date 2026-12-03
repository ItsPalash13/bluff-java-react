package com.palashvishwas.games.spring_bluff.auth.authentication.adapter.in.security;

import java.io.IOException;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import com.palashvishwas.games.spring_bluff.auth.authentication.application.port.in.SessionUseCase;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class SuccessHandler implements AuthenticationSuccessHandler {

	private final SessionUseCase sessionUseCase;

	public SuccessHandler(SessionUseCase sessionUseCase) {
		this.sessionUseCase = sessionUseCase;
	}

	@Override
	public void onAuthenticationSuccess(
			HttpServletRequest request,
			HttpServletResponse response,
			Authentication authentication) throws IOException {
		sessionUseCase.session(authentication.getName());
		response.setStatus(HttpStatus.OK.value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.getWriter().write("{\"authenticated\":true}");
	}
}
