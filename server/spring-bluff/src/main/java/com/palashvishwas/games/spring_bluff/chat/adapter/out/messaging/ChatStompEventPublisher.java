package com.palashvishwas.games.spring_bluff.chat.adapter.out.messaging;

import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import com.palashvishwas.games.spring_bluff.chat.adapter.in.web.response.ChatEventResponse;
import com.palashvishwas.games.spring_bluff.chat.application.result.ChatRealtimeEvent;

/**
 * Outbound: app {@link ChatRealtimeEvent} → STOMP MESSAGE on the room topic.
 * Pair with {@link SpringChatEventPublisher} (application-event hop).
 */
@Component
public class ChatStompEventPublisher {

	private final SimpMessagingTemplate messagingTemplate;

	public ChatStompEventPublisher(SimpMessagingTemplate messagingTemplate) {
		this.messagingTemplate = messagingTemplate;
	}

	@EventListener
	public void onChatEvent(ChatRealtimeEvent event) {
		messagingTemplate.convertAndSend(
				"/topic/rooms/" + event.roomCode(),
				ChatEventResponse.from(event));
	}
}
