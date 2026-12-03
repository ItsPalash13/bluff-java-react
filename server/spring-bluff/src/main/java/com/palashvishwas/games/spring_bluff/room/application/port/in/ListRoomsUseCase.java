package com.palashvishwas.games.spring_bluff.room.application.port.in;

import java.util.List;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomView;

public interface ListRoomsUseCase {

	List<RoomView> listFor(Actor actor);
}
