package com.palashvishwas.games.spring_bluff.identity.user.application.service;

import java.util.Optional;

import org.springframework.stereotype.Service;

import com.palashvishwas.games.spring_bluff.identity.user.application.port.in.UserQuery;
import com.palashvishwas.games.spring_bluff.identity.user.application.port.out.UserRepository;
import com.palashvishwas.games.spring_bluff.identity.user.application.result.UserCredentials;
import com.palashvishwas.games.spring_bluff.identity.user.application.result.UserView;
import com.palashvishwas.games.spring_bluff.identity.user.domain.model.User;

@Service
public class UserQueryService implements UserQuery {

	private final UserRepository userRepository;

	public UserQueryService(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@Override
	public boolean existsByEmail(String email) {
		String normalized = normalize(email);
		if (normalized == null) {
			return false;
		}
		return userRepository.existsByEmail(normalized);
	}

	@Override
	public Optional<UserView> findByEmail(String email) {
		String normalized = normalize(email);
		if (normalized == null) {
			return Optional.empty();
		}
		return userRepository.findByEmail(normalized).map(UserView::from);
	}

	@Override
	public Optional<UserCredentials> findCredentialsByEmail(String email) {
		String normalized = normalize(email);
		if (normalized == null) {
			return Optional.empty();
		}
		return userRepository.findByEmail(normalized)
				.map(user -> new UserCredentials(user.getId(), user.getEmail(), user.getPasswordHash()));
	}

	private static String normalize(String email) {
		if (email == null || email.isBlank()) {
			return null;
		}
		return User.normalizeEmail(email);
	}
}
