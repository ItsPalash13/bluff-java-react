package com.palashvishwas.games.spring_bluff.auth.application.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.palashvishwas.games.spring_bluff.auth.application.command.SignUpCommand;
import com.palashvishwas.games.spring_bluff.auth.application.port.in.SignUpUseCase;
import com.palashvishwas.games.spring_bluff.auth.application.port.out.PasswordHasher;
import com.palashvishwas.games.spring_bluff.platform.exception.ConflictException;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;
import com.palashvishwas.games.spring_bluff.user.application.command.CreateUserCommand;
import com.palashvishwas.games.spring_bluff.user.application.port.in.CreateUserUseCase;
import com.palashvishwas.games.spring_bluff.user.application.port.in.UserQuery;
import com.palashvishwas.games.spring_bluff.user.application.result.UserView;

@Service
public class SignUpService implements SignUpUseCase {

	private final UserQuery userQuery;
	private final CreateUserUseCase createUser;
	private final PasswordHasher passwordHasher;

	public SignUpService(UserQuery userQuery, CreateUserUseCase createUser, PasswordHasher passwordHasher) {
		this.userQuery = userQuery;
		this.createUser = createUser;
		this.passwordHasher = passwordHasher;
	}

	@Override
	@Transactional
	public UserView signUp(SignUpCommand command) {
		if (isBlank(command.name()) || isBlank(command.email()) || isBlank(command.password())) {
			throw new ValidationException("Name, email and password are required");
		}
		if (userQuery.existsByEmail(command.email())) {
			throw new ConflictException("Email already registered");
		}
		return createUser.create(new CreateUserCommand(
				command.email(),
				passwordHasher.hash(command.password()),
				command.name()));
	}

	private static boolean isBlank(String value) {
		return value == null || value.isBlank();
	}
}
