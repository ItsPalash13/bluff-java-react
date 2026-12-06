package com.palashvishwas.games.spring_bluff.game.application.port.in;

import com.palashvishwas.games.spring_bluff.game.application.command.StartGameCommand;
import com.palashvishwas.games.spring_bluff.game.application.result.GameView;

public interface StartGameUseCase {

	GameView start(StartGameCommand command);
}
