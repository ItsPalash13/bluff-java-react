package com.palashvishwas.games.spring_bluff.room.application.port.in;

import java.util.Optional;

import com.palashvishwas.games.spring_bluff.actor.domain.Actor;

public interface RoomMembershipQuery {

	Optional<String> roleInRoom(Actor actor, Long roomId);
}
