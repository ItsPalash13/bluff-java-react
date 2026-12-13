package com.palashvishwas.games.spring_bluff.game.application.port.in;

import com.palashvishwas.games.spring_bluff.game.application.command.PassTurnCommand;
import com.palashvishwas.games.spring_bluff.game.application.result.GameView;

public interface PassTurnUseCase {

	GameView pass(PassTurnCommand command);
}
