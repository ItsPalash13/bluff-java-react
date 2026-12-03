package com.palashvishwas.games.spring_bluff.identity.user.adapter.out.persistence;

import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.palashvishwas.games.spring_bluff.identity.user.application.port.out.UserRepository;
import com.palashvishwas.games.spring_bluff.identity.user.domain.model.User;

@Repository
public class UserPersistenceAdapter implements UserRepository {

	private final SpringDataUserRepository repository;

	UserPersistenceAdapter(SpringDataUserRepository repository) {
		this.repository = repository;
	}

	@Override
	public boolean existsByEmail(String email) {
		return repository.existsByEmail(email);
	}

	@Override
	public Optional<User> findByEmail(String email) {
		return repository.findByEmail(email).map(UserMapper::toDomain);
	}

	@Override
	public User save(User user) {
		return UserMapper.toDomain(repository.save(UserMapper.toEntity(user)));
	}
}
