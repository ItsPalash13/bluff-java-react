package com.palashvishwas.games.spring_bluff.room.application.port.in;

import com.palashvishwas.games.spring_bluff.room.application.command.RoomActorCommand;

public interface LeaveRoomUseCase {

	void leave(RoomActorCommand command);
}
