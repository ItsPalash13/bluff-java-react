package com.palashvishwas.games.spring_bluff.auth.authorization.application.port.in;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.ForbiddenException;

/**
 * Domain RBAC checker — not Spring Security.
 * <p>
 * Spring Security authenticates the session and can gate HTTP methods; this port
 * answers "does this Actor (+ optional contextual role) imply permission?" from the
 * role/permission catalog. Callers that own context (e.g. room membership) resolve
 * the contextual role first, then call here. Independent of SecurityContext so
 * application services can enforce the same rules without depending on the web layer.
 */
public interface AuthorizationChecker {

	boolean hasGlobal(Actor actor, String permission);

	boolean hasPermission(Actor actor, String contextualRoleCode, String permission);

	default void requireGlobal(Actor actor, String permission) {
		if (!hasGlobal(actor, permission)) {
			throw new ForbiddenException("Not allowed: " + permission);
		}
	}

	default void requirePermission(Actor actor, String contextualRoleCode, String permission) {
		if (!hasPermission(actor, contextualRoleCode, permission)) {
			throw new ForbiddenException("Not allowed: " + permission);
		}
	}
}
