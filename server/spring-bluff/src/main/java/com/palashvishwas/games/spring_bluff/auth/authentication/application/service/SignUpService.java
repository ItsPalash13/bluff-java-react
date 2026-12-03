package com.palashvishwas.games.spring_bluff.auth.authentication.application.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.palashvishwas.games.spring_bluff.auth.authentication.application.command.SignUpCommand;
import com.palashvishwas.games.spring_bluff.auth.authentication.application.port.in.SignUpUseCase;
import com.palashvishwas.games.spring_bluff.auth.authentication.application.port.out.PasswordHasher;
import com.palashvishwas.games.spring_bluff.auth.authorization.application.port.in.AssignGlobalRoleUseCase;
import com.palashvishwas.games.spring_bluff.auth.authorization.domain.RoleCodes;
import com.palashvishwas.games.spring_bluff.platform.exception.ConflictException;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;
import com.palashvishwas.games.spring_bluff.identity.user.application.command.CreateUserCommand;
import com.palashvishwas.games.spring_bluff.identity.user.application.port.in.CreateUserUseCase;
import com.palashvishwas.games.spring_bluff.identity.user.application.port.in.UserQuery;
import com.palashvishwas.games.spring_bluff.identity.user.application.result.UserView;

@Service
public class SignUpService implements SignUpUseCase {

	private final UserQuery userQuery;
	private final CreateUserUseCase createUser;
	private final PasswordHasher passwordHasher;
	private final AssignGlobalRoleUseCase assignGlobalRole;

	public SignUpService(
			UserQuery userQuery,
			CreateUserUseCase createUser,
			PasswordHasher passwordHasher,
			AssignGlobalRoleUseCase assignGlobalRole) {
		this.userQuery = userQuery;
		this.createUser = createUser;
		this.passwordHasher = passwordHasher;
		this.assignGlobalRole = assignGlobalRole;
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
		UserView created = createUser.create(new CreateUserCommand(
				command.email(),
				passwordHasher.hash(command.password()),
				command.name()));
		assignGlobalRole.assign(created.id(), RoleCodes.USER);
		return created;
	}

	private static boolean isBlank(String value) {
		return value == null || value.isBlank();
	}
}
