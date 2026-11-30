package com.palashvishwas.games.spring_bluff.auth.application.port.in;

import com.palashvishwas.games.spring_bluff.auth.application.command.SignUpCommand;
import com.palashvishwas.games.spring_bluff.user.application.result.UserView;

public interface SignUpUseCase {

	UserView signUp(SignUpCommand command);
}
