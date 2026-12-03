package com.palashvishwas.games.spring_bluff.auth.authorization.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.AnonymousActor;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.UserActor;
import com.palashvishwas.games.spring_bluff.auth.authorization.application.port.out.RoleCatalog;
import com.palashvishwas.games.spring_bluff.auth.authorization.domain.PermissionCodes;
import com.palashvishwas.games.spring_bluff.auth.authorization.domain.RoleCodes;

@ExtendWith(MockitoExtension.class)
class AuthorizationCheckerServiceTest {

	@Mock
	private RoleCatalog roleCatalog;

	@InjectMocks
	private AuthorizationCheckerService checker;

	@Test
	void hasGlobalUsesCatalogForUser() {
		when(roleCatalog.globalPermissionCodesForUser(1L)).thenReturn(Set.of(PermissionCodes.CREATE_ROOM));

		assertThat(checker.hasGlobal(UserActor.of(1L), PermissionCodes.CREATE_ROOM)).isTrue();
		assertThat(checker.hasGlobal(UserActor.of(1L), PermissionCodes.LOCK_ROOM)).isFalse();
	}

	@Test
	void hasGlobalUsesAnonymousRoleForVisitor() {
		when(roleCatalog.permissionCodesForRole(RoleCodes.ANONYMOUS))
				.thenReturn(Set.of(PermissionCodes.CREATE_ROOM, PermissionCodes.JOIN_ROOM));

		AnonymousActor visitor = AnonymousActor.of("anon-1");
		assertThat(checker.hasGlobal(visitor, PermissionCodes.CREATE_ROOM)).isTrue();
		assertThat(checker.hasGlobal(visitor, PermissionCodes.DELETE_ROOMS)).isFalse();
	}

	@Test
	void hasPermissionUnionsGlobalAndContextualRole() {
		when(roleCatalog.globalPermissionCodesForUser(1L)).thenReturn(Set.of(PermissionCodes.CREATE_ROOM));
		when(roleCatalog.permissionCodesForRole(RoleCodes.ROOM_ADMIN))
				.thenReturn(Set.of(PermissionCodes.LOCK_ROOM, PermissionCodes.LEAVE_ROOM));

		UserActor actor = UserActor.of(1L);
		assertThat(checker.hasPermission(actor, RoleCodes.ROOM_ADMIN, PermissionCodes.LOCK_ROOM)).isTrue();
		assertThat(checker.hasPermission(actor, RoleCodes.ROOM_ADMIN, PermissionCodes.CREATE_ROOM)).isTrue();
		assertThat(checker.hasPermission(actor, RoleCodes.ROOM_ADMIN, PermissionCodes.DELETE_ROOMS)).isFalse();
	}
}
