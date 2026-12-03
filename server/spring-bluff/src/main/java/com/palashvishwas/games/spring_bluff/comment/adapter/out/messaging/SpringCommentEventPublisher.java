package com.palashvishwas.games.spring_bluff.comment.adapter.out.messaging;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import com.palashvishwas.games.spring_bluff.comment.application.port.out.CommentEventPublisher;
import com.palashvishwas.games.spring_bluff.comment.application.result.CommentRealtimeEvent;

@Component
public class SpringCommentEventPublisher implements CommentEventPublisher {

	private final ApplicationEventPublisher applicationEventPublisher;

	public SpringCommentEventPublisher(ApplicationEventPublisher applicationEventPublisher) {
		this.applicationEventPublisher = applicationEventPublisher;
	}

	@Override
	public void publish(CommentRealtimeEvent event) {
		applicationEventPublisher.publishEvent(event);
	}
}
