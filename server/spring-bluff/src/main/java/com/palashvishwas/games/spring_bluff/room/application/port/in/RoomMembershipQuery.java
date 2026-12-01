package com.palashvishwas.games.spring_bluff.room.application.port.in;

import java.util.Optional;

public interface RoomMembershipQuery {

	Optional<String> roleInRoom(Long userId, Long roomId);
}
