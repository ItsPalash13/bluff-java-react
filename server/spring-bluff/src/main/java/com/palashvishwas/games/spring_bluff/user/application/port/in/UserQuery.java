package com.palashvishwas.games.spring_bluff.user.application.port.in;

import java.util.Optional;

import com.palashvishwas.games.spring_bluff.user.application.result.UserCredentials;
import com.palashvishwas.games.spring_bluff.user.application.result.UserView;

public interface UserQuery {

	boolean existsByEmail(String email);

	Optional<UserView> findByEmail(String email);

	Optional<UserCredentials> findCredentialsByEmail(String email);
}
