package com.palashvishwas.games.spring_bluff.auth.authorization.application.service;

import java.util.HashSet;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.AnonymousActor;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.UserActor;
import com.palashvishwas.games.spring_bluff.auth.authorization.application.port.in.AuthorizationChecker;
import com.palashvishwas.games.spring_bluff.auth.authorization.application.port.out.RoleCatalog;
import com.palashvishwas.games.spring_bluff.auth.authorization.domain.RoleCodes;

/**
 * Merges global grants for the Actor with an optional contextual role's permissions.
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
	public boolean hasGlobal(Actor actor, String permission) {
		return hasPermission(actor, null, permission);
	}

	@Override
	public boolean hasPermission(Actor actor, String contextualRoleCode, String permission) {
		if (actor == null || permission == null || permission.isBlank()) {
			return false;
		}
		Set<String> effective = new HashSet<>(globalPermissions(actor));
		if (contextualRoleCode != null && !contextualRoleCode.isBlank()) {
			effective.addAll(roleCatalog.permissionCodesForRole(contextualRoleCode));
		}
		return effective.contains(permission);
	}

	private Set<String> globalPermissions(Actor actor) {
		return switch (actor) {
			case UserActor user -> roleCatalog.globalPermissionCodesForUser(user.userId());
			case AnonymousActor ignored -> roleCatalog.permissionCodesForRole(RoleCodes.ANONYMOUS);
		};
	}
}
