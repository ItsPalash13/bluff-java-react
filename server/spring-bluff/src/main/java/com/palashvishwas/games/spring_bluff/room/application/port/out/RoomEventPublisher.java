package com.palashvishwas.games.spring_bluff.room.application.port.out;

import com.palashvishwas.games.spring_bluff.room.application.result.RoomRealtimeEvent;

public interface RoomEventPublisher {

	void publish(RoomRealtimeEvent event);
}
