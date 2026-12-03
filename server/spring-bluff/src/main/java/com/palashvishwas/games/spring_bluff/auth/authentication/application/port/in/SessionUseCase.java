package com.palashvishwas.games.spring_bluff.auth.authentication.application.port.in;

import com.palashvishwas.games.spring_bluff.auth.authentication.application.result.SessionView;

public interface SessionUseCase {

	SessionView session(String email);
}
