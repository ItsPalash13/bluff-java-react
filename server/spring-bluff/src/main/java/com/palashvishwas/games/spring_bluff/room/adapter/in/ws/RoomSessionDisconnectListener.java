package com.palashvishwas.games.spring_bluff.room.adapter.in.ws;

import java.util.Map;

import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.room.application.port.in.RoomPresencePort;

/**
 * websoc8 — Hard drop (network, tab kill, heartbeat timeout).
 * Same detach as interceptor UNSUBSCRIBE/DISCONNECT; different entry point.
 */
@Component
public class RoomSessionDisconnectListener {

	private final RoomPresencePort roomPresence;

	public RoomSessionDisconnectListener(RoomPresencePort roomPresence) {
		this.roomPresence = roomPresence;
	}

	@EventListener
	public void onDisconnect(SessionDisconnectEvent event) {
		StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
		Map<String, Object> attrs = accessor.getSessionAttributes();
		if (attrs == null) {
			return;
		}
		Object roomId = attrs.get(RoomSubscriptionInterceptor.ATTR_ROOM_ID);
		Object actor = attrs.get(RoomSubscriptionInterceptor.ATTR_ACTOR);
		if (roomId instanceof Long id && actor instanceof Actor present) {
			// websoc8 → RoomPresenceService.detach (may start websoc8.1 grace)
			roomPresence.detach(id, present, event.getSessionId());
		}
	}
}
