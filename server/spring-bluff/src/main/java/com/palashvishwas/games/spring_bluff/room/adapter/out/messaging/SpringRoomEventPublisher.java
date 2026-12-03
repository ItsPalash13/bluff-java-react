package com.palashvishwas.games.spring_bluff.room.adapter.out.messaging;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomEventPublisher;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomRealtimeEvent;

/**
 * websoc6.1 — App-layer announce → Spring ApplicationEvent (not STOMP yet).
 * Next: RoomStompEventPublisher (websoc7).
 */
@Component
public class SpringRoomEventPublisher implements RoomEventPublisher {

	private final ApplicationEventPublisher applicationEventPublisher;

	public SpringRoomEventPublisher(ApplicationEventPublisher applicationEventPublisher) {
		this.applicationEventPublisher = applicationEventPublisher;
	}

	@Override
	public void publish(RoomRealtimeEvent event) {
		applicationEventPublisher.publishEvent(event);
	}
}
