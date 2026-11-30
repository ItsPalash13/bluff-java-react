package com.palashvishwas.games.spring_bluff.auth.application.port.in;

import com.palashvishwas.games.spring_bluff.auth.application.result.SessionView;

public interface SessionUseCase {

	SessionView session(String email);
}
