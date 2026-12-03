package com.palashvishwas.games.spring_bluff.identity.actor.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.IdentityMode;

@ConfigurationProperties(prefix = "bluff.identity")
public class IdentityProperties {

	private IdentityMode mode = IdentityMode.AUTHENTICATED;

	public IdentityMode getMode() {
		return mode;
	}

	public void setMode(IdentityMode mode) {
		this.mode = mode == null ? IdentityMode.AUTHENTICATED : mode;
	}

	public boolean allowsAnonymous() {
		return mode == IdentityMode.ANONYMOUS || mode == IdentityMode.OPTIONAL;
	}

	public boolean allowsRegisteredAuth() {
		return mode == IdentityMode.AUTHENTICATED || mode == IdentityMode.OPTIONAL;
	}
}
