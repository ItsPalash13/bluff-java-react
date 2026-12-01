package com.palashvishwas.games.spring_bluff.authentication.application.port.in;

import com.palashvishwas.games.spring_bluff.authentication.application.result.SessionView;

public interface SessionUseCase {

	SessionView session(String email);
}
