package com.palashvishwas.games.spring_bluff.auth.authentication.application.port.in;

import com.palashvishwas.games.spring_bluff.auth.authentication.application.command.SignUpCommand;
import com.palashvishwas.games.spring_bluff.identity.user.application.result.UserView;

public interface SignUpUseCase {

	UserView signUp(SignUpCommand command);
}
