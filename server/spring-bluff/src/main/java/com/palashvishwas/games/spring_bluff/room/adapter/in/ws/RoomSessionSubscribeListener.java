package com.palashvishwas.games.spring_bluff.room.adapter.in.ws;

import java.util.Map;

import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionSubscribeEvent;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.room.application.port.in.RoomPresencePort;

/**
 * websoc6 — After websoc5 (broker registered the topic), mark the member online.
 * Runs on SessionSubscribeEvent so the subscriber can receive their own online event.
 */
@Component
public class RoomSessionSubscribeListener {

	private final RoomPresencePort roomPresence;

	public RoomSessionSubscribeListener(RoomPresencePort roomPresence) {
		this.roomPresence = roomPresence;
	}

	@EventListener
	public void onSubscribe(SessionSubscribeEvent event) {
		StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
		String destination = accessor.getDestination();
		if (destination == null || !destination.startsWith("/topic/rooms/")) {
			return;
		}
		Map<String, Object> attrs = accessor.getSessionAttributes();
		if (attrs == null) {
			return;
		}
		Object roomId = attrs.get(RoomSubscriptionInterceptor.ATTR_ROOM_ID);
		Object actor = attrs.get(RoomSubscriptionInterceptor.ATTR_ACTOR);
		if (roomId instanceof Long id && actor instanceof Actor present) {
			String connectionId = accessor.getSessionId();
			if (connectionId != null) {
				// websoc6 → RoomPresenceService.attach (may publish → websoc6.1 / websoc7)
				roomPresence.attach(id, present, connectionId);
			}
		}
	}
}
