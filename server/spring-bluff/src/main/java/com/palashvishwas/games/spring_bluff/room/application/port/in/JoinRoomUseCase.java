package com.palashvishwas.games.spring_bluff.room.application.port.in;

import com.palashvishwas.games.spring_bluff.room.application.command.RoomActorCommand;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomView;

public interface JoinRoomUseCase {

	RoomView joinAsPlayer(RoomActorCommand command);

	RoomView joinAsSpectator(RoomActorCommand command);
}
