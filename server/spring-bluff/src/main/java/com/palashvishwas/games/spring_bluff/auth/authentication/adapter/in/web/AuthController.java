package com.palashvishwas.games.spring_bluff.auth.authentication.adapter.in.web;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.palashvishwas.games.spring_bluff.auth.authentication.adapter.in.web.mapper.AuthMapper;
import com.palashvishwas.games.spring_bluff.auth.authentication.adapter.in.web.request.RegisterRequest;
import com.palashvishwas.games.spring_bluff.auth.authentication.adapter.in.web.response.RegisterResponse;
import com.palashvishwas.games.spring_bluff.auth.authentication.adapter.in.web.response.SessionResponse;
import com.palashvishwas.games.spring_bluff.auth.authentication.application.command.SignUpCommand;
import com.palashvishwas.games.spring_bluff.auth.authentication.application.port.in.SessionUseCase;
import com.palashvishwas.games.spring_bluff.auth.authentication.application.port.in.SignUpUseCase;
import com.palashvishwas.games.spring_bluff.platform.exception.UnauthorizedException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final SignUpUseCase signUpUseCase;
	private final SessionUseCase sessionUseCase;
	private final AuthMapper authMapper;

	public AuthController(SignUpUseCase signUpUseCase, SessionUseCase sessionUseCase, AuthMapper authMapper) {
		this.signUpUseCase = signUpUseCase;
		this.sessionUseCase = sessionUseCase;
		this.authMapper = authMapper;
	}

	@PostMapping("/signup")
	@ResponseStatus(HttpStatus.CREATED)
	public RegisterResponse signup(@RequestBody RegisterRequest request) {
		SignUpCommand command = new SignUpCommand(request.getName(), request.getEmail(), request.getPassword());
		return authMapper.toRegisterResponse(signUpUseCase.signUp(command));
	}

	@GetMapping("/session")
	public SessionResponse session(Authentication authentication) {
		if (authentication == null
				|| !authentication.isAuthenticated()
				|| authentication instanceof AnonymousAuthenticationToken
				|| authentication.getName() == null) {
			throw new UnauthorizedException("Not authenticated");
		}
		return authMapper.toSessionResponse(sessionUseCase.session(authentication.getName()));
	}
}
