package com.palashvishwas.games.spring_bluff.chat.application.port.out;

import com.palashvishwas.games.spring_bluff.chat.application.result.ChatRealtimeEvent;

public interface ChatEventPublisher {

	void publish(ChatRealtimeEvent event);
}
