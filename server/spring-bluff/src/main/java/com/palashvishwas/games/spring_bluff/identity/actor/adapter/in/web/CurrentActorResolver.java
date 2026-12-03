package com.palashvishwas.games.spring_bluff.identity.actor.adapter.in.web;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.palashvishwas.games.spring_bluff.identity.actor.application.port.in.CurrentActor;
import com.palashvishwas.games.spring_bluff.identity.actor.config.IdentityProperties;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.AnonymousActor;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.UserActor;
import com.palashvishwas.games.spring_bluff.platform.exception.UnauthorizedException;
import com.palashvishwas.games.spring_bluff.identity.user.application.port.in.UserQuery;
import com.palashvishwas.games.spring_bluff.identity.user.application.result.UserView;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@Component
public class CurrentActorResolver implements CurrentActor {

	private final UserQuery userQuery;
	private final IdentityProperties identityProperties;

	public CurrentActorResolver(UserQuery userQuery, IdentityProperties identityProperties) {
		this.userQuery = userQuery;
		this.identityProperties = identityProperties;
	}

	@Override
	public Actor requireActor() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (isRegistered(authentication)) {
			UserView user = userQuery.findByEmail(authentication.getName())
					.orElseThrow(() -> new UnauthorizedException("Not authenticated"));
			return UserActor.of(user.id());
		}
		if (identityProperties.allowsAnonymous()) {
			return anonymousFromSession();
		}
		throw new UnauthorizedException("Not authenticated");
	}

	private static boolean isRegistered(Authentication authentication) {
		return authentication != null
				&& authentication.isAuthenticated()
				&& !(authentication instanceof AnonymousAuthenticationToken)
				&& authentication.getName() != null
				&& !authentication.getName().isBlank();
	}

	private AnonymousActor anonymousFromSession() {
		HttpServletRequest request = currentRequest();
		HttpSession session = request.getSession(true);
		Object existing = session.getAttribute(AnonymousSessionKeys.ANONYMOUS_ID);
		if (existing instanceof String id && !id.isBlank()) {
			return AnonymousActor.of(id);
		}
		AnonymousActor created = AnonymousActor.create();
		session.setAttribute(AnonymousSessionKeys.ANONYMOUS_ID, created.id());
		return created;
	}

	private static HttpServletRequest currentRequest() {
		ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
		if (attrs == null) {
			throw new UnauthorizedException("Not authenticated");
		}
		return attrs.getRequest();
	}
}
