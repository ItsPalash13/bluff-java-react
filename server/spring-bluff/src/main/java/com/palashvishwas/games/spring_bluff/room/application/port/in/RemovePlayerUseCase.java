package com.palashvishwas.games.spring_bluff.room.application.port.in;

import com.palashvishwas.games.spring_bluff.room.application.command.RemovePlayerCommand;

public interface RemovePlayerUseCase {

	void remove(RemovePlayerCommand command);
}
