package com.palashvishwas.games.spring_bluff.room.adapter.in.ws;

import java.util.Map;

import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.stereotype.Component;

import com.palashvishwas.games.spring_bluff.identity.actor.adapter.in.web.AnonymousSessionKeys;
import com.palashvishwas.games.spring_bluff.identity.actor.config.IdentityProperties;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.AnonymousActor;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.UserActor;
import com.palashvishwas.games.spring_bluff.platform.exception.UnauthorizedException;
import com.palashvishwas.games.spring_bluff.identity.user.application.port.in.UserQuery;
import com.palashvishwas.games.spring_bluff.identity.user.application.result.UserView;

/**
 * websoc3.1 — Resolve "who is on this call?" from WS session attrs (copied at websoc2).
 */
@Component
public class WsActorResolver {

	private final UserQuery userQuery;
	private final IdentityProperties identityProperties;

	public WsActorResolver(UserQuery userQuery, IdentityProperties identityProperties) {
		this.userQuery = userQuery;
		this.identityProperties = identityProperties;
	}

	/** websoc3.1 — Logged-in user from SecurityContext, else anonymous id from session. */
	public Actor resolve(StompHeaderAccessor accessor) {
		Map<String, Object> attrs = accessor.getSessionAttributes();
		Authentication authentication = authentication(attrs);
		if (isRegistered(authentication)) {
			UserView user = userQuery.findByEmail(authentication.getName())
					.orElseThrow(() -> new UnauthorizedException("Not authenticated"));
			return UserActor.of(user.id());
		}
		if (!identityProperties.allowsAnonymous()) {
			throw new UnauthorizedException("Not authenticated");
		}
		if (attrs != null) {
			Object existing = attrs.get(AnonymousSessionKeys.ANONYMOUS_ID);
			if (existing instanceof String id && !id.isBlank()) {
				return AnonymousActor.of(id);
			}
		}
		throw new UnauthorizedException("Anonymous identity required — call /api/actor/me first");
	}

	private static Authentication authentication(Map<String, Object> attrs) {
		if (attrs == null) {
			return null;
		}
		Object context = attrs.get("SPRING_SECURITY_CONTEXT");
		if (context instanceof SecurityContext securityContext) {
			return securityContext.getAuthentication();
		}
		return null;
	}

	private static boolean isRegistered(Authentication authentication) {
		return authentication != null
				&& authentication.isAuthenticated()
				&& !(authentication instanceof AnonymousAuthenticationToken)
				&& authentication.getName() != null
				&& !authentication.getName().isBlank();
	}
}
