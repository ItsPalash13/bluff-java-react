package com.palashvishwas.games.spring_bluff.authorization.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.palashvishwas.games.spring_bluff.authorization.application.port.out.RoleCatalog;
import com.palashvishwas.games.spring_bluff.authorization.domain.PermissionCodes;
import com.palashvishwas.games.spring_bluff.authorization.domain.RoleCodes;

@ExtendWith(MockitoExtension.class)
class AuthorizationCheckerServiceTest {

	@Mock
	private RoleCatalog roleCatalog;

	@InjectMocks
	private AuthorizationCheckerService checker;

	@Test
	void hasGlobalUsesCatalog() {
		when(roleCatalog.globalPermissionCodesForUser(1L)).thenReturn(Set.of(PermissionCodes.CREATE_ROOM));

		assertThat(checker.hasGlobal(1L, PermissionCodes.CREATE_ROOM)).isTrue();
		assertThat(checker.hasGlobal(1L, PermissionCodes.LOCK_ROOM)).isFalse();
	}

	@Test
	void hasPermissionUnionsGlobalAndContextualRole() {
		when(roleCatalog.globalPermissionCodesForUser(1L)).thenReturn(Set.of(PermissionCodes.CREATE_ROOM));
		when(roleCatalog.permissionCodesForRole(RoleCodes.ROOM_ADMIN))
				.thenReturn(Set.of(PermissionCodes.LOCK_ROOM, PermissionCodes.LEAVE_ROOM));

		assertThat(checker.hasPermission(1L, RoleCodes.ROOM_ADMIN, PermissionCodes.LOCK_ROOM)).isTrue();
		assertThat(checker.hasPermission(1L, RoleCodes.ROOM_ADMIN, PermissionCodes.CREATE_ROOM)).isTrue();
		assertThat(checker.hasPermission(1L, RoleCodes.ROOM_ADMIN, PermissionCodes.DELETE_ROOMS)).isFalse();
	}
}
