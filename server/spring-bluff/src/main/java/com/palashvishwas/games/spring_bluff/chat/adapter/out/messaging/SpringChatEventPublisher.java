package com.palashvishwas.games.spring_bluff.chat.adapter.out.messaging;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import com.palashvishwas.games.spring_bluff.chat.application.port.out.ChatEventPublisher;
import com.palashvishwas.games.spring_bluff.chat.application.result.ChatRealtimeEvent;

@Component
public class SpringChatEventPublisher implements ChatEventPublisher {

	private final ApplicationEventPublisher applicationEventPublisher;

	public SpringChatEventPublisher(ApplicationEventPublisher applicationEventPublisher) {
		this.applicationEventPublisher = applicationEventPublisher;
	}

	@Override
	public void publish(ChatRealtimeEvent event) {
		applicationEventPublisher.publishEvent(event);
	}
}
