package com.palashvishwas.games.spring_bluff.comment.adapter.in.ws;

import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import com.palashvishwas.games.spring_bluff.comment.adapter.in.web.response.CommentEventResponse;
import com.palashvishwas.games.spring_bluff.comment.application.result.CommentRealtimeEvent;

@Component
public class CommentStompEventPublisher {

	private final SimpMessagingTemplate messagingTemplate;

	public CommentStompEventPublisher(SimpMessagingTemplate messagingTemplate) {
		this.messagingTemplate = messagingTemplate;
	}

	@EventListener
	public void onCommentEvent(CommentRealtimeEvent event) {
		messagingTemplate.convertAndSend(
				"/topic/rooms/" + event.roomCode(),
				CommentEventResponse.from(event));
	}
}
