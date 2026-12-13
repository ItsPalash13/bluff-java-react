package com.palashvishwas.games.spring_bluff.feed.adapter.out.messaging;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import com.palashvishwas.games.spring_bluff.feed.application.port.out.FeedEventPublisher;
import com.palashvishwas.games.spring_bluff.feed.application.result.FeedRealtimeEvent;

@Component
public class SpringFeedEventPublisher implements FeedEventPublisher {

	private final ApplicationEventPublisher applicationEventPublisher;

	public SpringFeedEventPublisher(ApplicationEventPublisher applicationEventPublisher) {
		this.applicationEventPublisher = applicationEventPublisher;
	}

	@Override
	public void publish(FeedRealtimeEvent event) {
		applicationEventPublisher.publishEvent(event);
	}
}
