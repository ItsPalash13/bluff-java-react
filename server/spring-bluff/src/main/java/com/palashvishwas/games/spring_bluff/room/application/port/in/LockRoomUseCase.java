package com.palashvishwas.games.spring_bluff.room.application.port.in;

import com.palashvishwas.games.spring_bluff.room.application.command.RoomActorCommand;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomView;

public interface LockRoomUseCase {

	RoomView lock(RoomActorCommand command);

	RoomView unlock(RoomActorCommand command);
}
