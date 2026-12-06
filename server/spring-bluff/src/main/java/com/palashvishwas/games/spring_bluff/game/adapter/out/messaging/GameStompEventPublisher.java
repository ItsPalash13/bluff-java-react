package com.palashvishwas.games.spring_bluff.game.adapter.out.messaging;

import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import com.palashvishwas.games.spring_bluff.game.adapter.in.web.response.GameEventResponse;
import com.palashvishwas.games.spring_bluff.game.application.result.GameRealtimeEvent;

/**
 * Outbound: app {@link GameRealtimeEvent} → STOMP MESSAGE on the room topic
 * (same topic as room and chat events; clients tell them apart by {@code type}).
 * Public state only: hands are never broadcast.
 */
@Component
public class GameStompEventPublisher {

	private final SimpMessagingTemplate messagingTemplate;

	public GameStompEventPublisher(SimpMessagingTemplate messagingTemplate) {
		this.messagingTemplate = messagingTemplate;
	}

	@EventListener
	public void onGameEvent(GameRealtimeEvent event) {
		messagingTemplate.convertAndSend(
				"/topic/rooms/" + event.roomCode(),
				GameEventResponse.from(event));
	}
}
