package com.palashvishwas.games.spring_bluff.user.application.port.out;

import java.util.Optional;

import com.palashvishwas.games.spring_bluff.user.domain.model.User;

public interface UserRepository {

	boolean existsByEmail(String email);

	Optional<User> findByEmail(String email);

	User save(User user);
}
