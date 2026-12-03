package com.palashvishwas.games.spring_bluff.identity.actor.adapter.in.web;

import java.io.IOException;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import com.palashvishwas.games.spring_bluff.identity.actor.config.IdentityProperties;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.AnonymousActor;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Ensures a stable anonymous id exists in the HTTP session when identity mode allows visitors.
 */
public class AnonymousIdentityFilter extends OncePerRequestFilter {

	private final IdentityProperties identityProperties;

	public AnonymousIdentityFilter(IdentityProperties identityProperties) {
		this.identityProperties = identityProperties;
	}

	@Override
	protected void doFilterInternal(
			HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		if (identityProperties.allowsAnonymous() && !isRegistered()) {
			HttpSession session = request.getSession(true);
			Object existing = session.getAttribute(AnonymousSessionKeys.ANONYMOUS_ID);
			if (!(existing instanceof String id) || id.isBlank()) {
				session.setAttribute(AnonymousSessionKeys.ANONYMOUS_ID, AnonymousActor.create().id());
			}
		}
		filterChain.doFilter(request, response);
	}

	private static boolean isRegistered() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		return authentication != null
				&& authentication.isAuthenticated()
				&& !(authentication instanceof AnonymousAuthenticationToken)
				&& authentication.getName() != null
				&& !authentication.getName().isBlank();
	}
}
