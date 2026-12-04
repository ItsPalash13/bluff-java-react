package com.palashvishwas.games.spring_bluff.room.adapter.out.messaging;

import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import com.palashvishwas.games.spring_bluff.room.adapter.in.web.response.RoomEventResponse;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomRealtimeEvent;

/**
 * websoc7 — Outbound: app {@link RoomRealtimeEvent} → STOMP MESSAGE on the room topic.
 * Triggered after websoc6.1 ({@link SpringRoomEventPublisher}).
 */
@Component
public class RoomStompEventPublisher {

	private final SimpMessagingTemplate messagingTemplate;

	public RoomStompEventPublisher(SimpMessagingTemplate messagingTemplate) {
		this.messagingTemplate = messagingTemplate;
	}

	@EventListener
	public void onRoomEvent(RoomRealtimeEvent event) {
		// websoc7 — broker fans out to everyone subscribed to this room topic (websoc5 list)
		messagingTemplate.convertAndSend(
				"/topic/rooms/" + event.roomCode(),
				RoomEventResponse.from(event));
	}
}
