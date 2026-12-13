package com.palashvishwas.games.spring_bluff.feed.adapter.out.messaging;

import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import com.palashvishwas.games.spring_bluff.feed.adapter.in.web.response.FeedEventResponse;
import com.palashvishwas.games.spring_bluff.feed.application.result.FeedRealtimeEvent;

/**
 * Outbound: app {@link FeedRealtimeEvent} → STOMP MESSAGE on the room topic.
 * Pair with {@link SpringFeedEventPublisher} (application-event hop).
 */
@Component
public class FeedStompEventPublisher {

	private final SimpMessagingTemplate messagingTemplate;

	public FeedStompEventPublisher(SimpMessagingTemplate messagingTemplate) {
		this.messagingTemplate = messagingTemplate;
	}

	@EventListener
	public void onFeedEvent(FeedRealtimeEvent event) {
		messagingTemplate.convertAndSend(
				"/topic/rooms/" + event.roomCode(),
				FeedEventResponse.from(event));
	}
}
