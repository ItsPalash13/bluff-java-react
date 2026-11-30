package com.palashvishwas.games.spring_bluff.user.application.port.in;

import com.palashvishwas.games.spring_bluff.user.application.command.CreateUserCommand;
import com.palashvishwas.games.spring_bluff.user.application.result.UserView;

public interface CreateUserUseCase {

	UserView create(CreateUserCommand command);
}
