package com.palashvishwas.games.spring_bluff.auth.authentication.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.palashvishwas.games.spring_bluff.auth.authentication.application.command.SignUpCommand;
import com.palashvishwas.games.spring_bluff.auth.authentication.application.port.out.PasswordHasher;
import com.palashvishwas.games.spring_bluff.auth.authorization.application.port.in.AssignGlobalRoleUseCase;
import com.palashvishwas.games.spring_bluff.auth.authorization.domain.RoleCodes;
import com.palashvishwas.games.spring_bluff.platform.exception.ConflictException;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;
import com.palashvishwas.games.spring_bluff.identity.user.application.command.CreateUserCommand;
import com.palashvishwas.games.spring_bluff.identity.user.application.port.in.CreateUserUseCase;
import com.palashvishwas.games.spring_bluff.identity.user.application.port.in.UserQuery;
import com.palashvishwas.games.spring_bluff.identity.user.application.result.UserView;

@ExtendWith(MockitoExtension.class)
class SignUpServiceTest {

	@Mock
	private UserQuery userQuery;

	@Mock
	private CreateUserUseCase createUser;

	@Mock
	private AssignGlobalRoleUseCase assignGlobalRole;

	private final PasswordHasher passwordHasher = raw -> "hashed:" + raw;

	@Test
	void signUpCreatesUserAndAssignsUserRole() {
		SignUpService service = new SignUpService(userQuery, createUser, passwordHasher, assignGlobalRole);
		UserView created = new UserView(1L, "Alice", "alice@example.com");
		when(createUser.create(new CreateUserCommand("alice@example.com", "hashed:secret", "Alice")))
				.thenReturn(created);

		UserView result = service.signUp(new SignUpCommand("Alice", "alice@example.com", "secret"));

		assertThat(result).isEqualTo(created);
		verify(assignGlobalRole).assign(1L, RoleCodes.USER);
	}

	@Test
	void signUpRejectsMissingFields() {
		SignUpService service = new SignUpService(userQuery, createUser, passwordHasher, assignGlobalRole);

		assertThatThrownBy(() -> service.signUp(new SignUpCommand("Alice", "alice@example.com", " ")))
				.isInstanceOf(ValidationException.class);
		verify(createUser, never()).create(any());
		verify(assignGlobalRole, never()).assign(any(), any());
	}

	@Test
	void signUpRejectsExistingEmail() {
		SignUpService service = new SignUpService(userQuery, createUser, passwordHasher, assignGlobalRole);
		when(userQuery.existsByEmail("alice@example.com")).thenReturn(true);

		assertThatThrownBy(() -> service.signUp(new SignUpCommand("Alice", "alice@example.com", "secret")))
				.isInstanceOf(ConflictException.class);
		verify(createUser, never()).create(any());
		verify(assignGlobalRole, never()).assign(any(), any());
	}
}
