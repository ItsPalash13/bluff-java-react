package com.palashvishwas.games.spring_bluff.game.adapter.out.messaging;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import com.palashvishwas.games.spring_bluff.game.application.port.out.GameEventPublisher;
import com.palashvishwas.games.spring_bluff.game.application.result.GameRealtimeEvent;

@Component
public class SpringGameEventPublisher implements GameEventPublisher {

	private final ApplicationEventPublisher applicationEventPublisher;

	public SpringGameEventPublisher(ApplicationEventPublisher applicationEventPublisher) {
		this.applicationEventPublisher = applicationEventPublisher;
	}

	@Override
	public void publish(GameRealtimeEvent event) {
		applicationEventPublisher.publishEvent(event);
	}
}
