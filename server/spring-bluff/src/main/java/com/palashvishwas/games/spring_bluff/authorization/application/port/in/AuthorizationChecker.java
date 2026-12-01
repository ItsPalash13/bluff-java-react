package com.palashvishwas.games.spring_bluff.authorization.application.port.in;

import com.palashvishwas.games.spring_bluff.platform.exception.ForbiddenException;

/**
 * Domain RBAC checker — not Spring Security.
 * <p>
 * Spring Security authenticates the session and can gate HTTP methods; this port
 * answers "does userId (+ optional contextual role) imply permission?" from the
 * role/permission catalog. Callers that own context (e.g. room membership) resolve
 * the contextual role first, then call here. Independent of SecurityContext so
 * application services can enforce the same rules without depending on the web layer.
 */
public interface AuthorizationChecker {

	boolean hasGlobal(Long userId, String permission);

	boolean hasPermission(Long userId, String contextualRoleCode, String permission);

	default void requireGlobal(Long userId, String permission) {
		if (!hasGlobal(userId, permission)) {
			throw new ForbiddenException("Not allowed: " + permission);
		}
	}

	default void requirePermission(Long userId, String contextualRoleCode, String permission) {
		if (!hasPermission(userId, contextualRoleCode, permission)) {
			throw new ForbiddenException("Not allowed: " + permission);
		}
	}
}
