package com.palashvishwas.games.spring_bluff.game.application.port.out;

import com.palashvishwas.games.spring_bluff.game.application.result.GameRealtimeEvent;

public interface GameEventPublisher {

	void publish(GameRealtimeEvent event);
}
