package com.palashvishwas.games.spring_bluff.auth.authentication.adapter.in.security;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.palashvishwas.games.spring_bluff.identity.user.application.port.in.UserQuery;
import com.palashvishwas.games.spring_bluff.identity.user.application.result.UserCredentials;

@Service
public class CustomUserDetailsService implements UserDetailsService {

	private final UserQuery userQuery;

	public CustomUserDetailsService(UserQuery userQuery) {
		this.userQuery = userQuery;
	}

	@Override
	public UserDetails loadUserByUsername(String username) {
		UserCredentials credentials = userQuery.findCredentialsByEmail(username)
				.orElseThrow(() -> new UsernameNotFoundException("User not found"));
		return User.withUsername(credentials.email())
				.password(credentials.passwordHash())
				.roles("USER")
				.build();
	}
}
