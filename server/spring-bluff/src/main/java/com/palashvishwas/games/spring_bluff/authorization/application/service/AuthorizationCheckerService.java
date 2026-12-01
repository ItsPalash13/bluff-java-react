package com.palashvishwas.games.spring_bluff.authorization.application.service;

import java.util.HashSet;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.palashvishwas.games.spring_bluff.authorization.application.port.in.AuthorizationChecker;
import com.palashvishwas.games.spring_bluff.authorization.application.port.out.RoleCatalog;

/**
 * Merges global user grants with an optional contextual role's permissions.
 * Room-scoped roles (PLAYER, ROOM_ADMIN, …) are not stored on the SecurityContext
 * because they vary per resource; the caller supplies the role code when known.
 */
@Service
public class AuthorizationCheckerService implements AuthorizationChecker {

	private final RoleCatalog roleCatalog;

	public AuthorizationCheckerService(RoleCatalog roleCatalog) {
		this.roleCatalog = roleCatalog;
	}

	@Override
	public boolean hasGlobal(Long userId, String permission) {
		// Global-only: ignore membership / contextual roles.
		return hasPermission(userId, null, permission);
	}

	@Override
	public boolean hasPermission(Long userId, String contextualRoleCode, String permission) {
		if (userId == null || permission == null || permission.isBlank()) {
			return false;
		}
		Set<String> effective = new HashSet<>(roleCatalog.globalPermissionCodesForUser(userId));
		if (contextualRoleCode != null && !contextualRoleCode.isBlank()) {
			effective.addAll(roleCatalog.permissionCodesForRole(contextualRoleCode));
		}
		return effective.contains(permission);
	}
}
