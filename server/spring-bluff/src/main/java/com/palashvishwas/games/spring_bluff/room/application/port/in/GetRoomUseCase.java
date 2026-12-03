package com.palashvishwas.games.spring_bluff.room.application.port.in;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomDetailView;

public interface GetRoomUseCase {

	RoomDetailView getForMember(Long roomId, Actor actor);
}
