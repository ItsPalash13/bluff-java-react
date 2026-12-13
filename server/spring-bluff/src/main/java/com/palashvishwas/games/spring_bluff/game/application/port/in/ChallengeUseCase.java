package com.palashvishwas.games.spring_bluff.game.application.port.in;

import com.palashvishwas.games.spring_bluff.game.application.command.ChallengeCommand;
import com.palashvishwas.games.spring_bluff.game.application.result.GameView;

public interface ChallengeUseCase {

	GameView challenge(ChallengeCommand command);
}
