package com.palashvishwas.games.spring_bluff.room.adapter.in.ws;

import java.security.Principal;
import java.util.Map;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.ForbiddenException;
import com.palashvishwas.games.spring_bluff.room.adapter.in.web.RoomCodeResolver;
import com.palashvishwas.games.spring_bluff.room.application.port.in.RoomPresencePort;

/**
 * websoc3 / websoc4 / websoc8 — Bouncer on inbound STOMP frames.
 * Does NOT add you to the topic (that's websoc5 in Spring's broker).
 * Presence attach is websoc6 ({@link RoomSessionSubscribeListener}), after the broker registers.
 */
@Component
public class RoomSubscriptionInterceptor implements ChannelInterceptor {

	public static final String ATTR_ACTOR = "bluff.actor";
	public static final String ATTR_ROOM_ID = "bluff.roomId";
	public static final String ATTR_ROOM_CODE = "bluff.roomCode";

	private final WsActorResolver wsActorResolver;
	private final RoomCodeResolver roomCodeResolver;
	private final RoomPresencePort roomPresence;

	public RoomSubscriptionInterceptor(
			WsActorResolver wsActorResolver,
			RoomCodeResolver roomCodeResolver,
			RoomPresencePort roomPresence) {
		this.wsActorResolver = wsActorResolver;
		this.roomCodeResolver = roomCodeResolver;
		this.roomPresence = roomPresence;
	}

	@Override
	public Message<?> preSend(Message<?> message, MessageChannel channel) {
		StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
		if (accessor == null) {
			return message;
		}
		// websoc3 — CONNECT: who are you?
		if (StompCommand.CONNECT.equals(accessor.getCommand())) {
			Actor actor = wsActorResolver.resolve(accessor);
			accessor.setUser(new ActorPrincipal(actor));
			if (accessor.getSessionAttributes() != null) {
				accessor.getSessionAttributes().put(ATTR_ACTOR, actor);
			}
			return message;
		}
		// websoc4 — SUBSCRIBE: may you listen to this room topic?
		if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
			authorizeSubscribe(accessor);
			// After we return, websoc5 (SimpleBroker in Spring) registers the subscription.
			return message;
		}
		// SEND to /app/... (e.g. feed) — membership gate before @MessageMapping
		if (StompCommand.SEND.equals(accessor.getCommand())) {
			authorizeSend(accessor);
			return message;
		}
		// websoc8 — polite leave of topic / STOMP disconnect
		if (StompCommand.UNSUBSCRIBE.equals(accessor.getCommand()) || StompCommand.DISCONNECT.equals(accessor.getCommand())) {
			handleDetach(accessor);
		}
		return message;
	}

	/** websoc4 — Membership gate + stash room on session for later attach/detach. */
	private void authorizeSubscribe(StompHeaderAccessor accessor) {
		String destination = accessor.getDestination();
		if (destination == null || !destination.startsWith("/topic/rooms/")) {
			return;
		}
		String roomCode = destination.substring("/topic/rooms/".length()).trim().toLowerCase(java.util.Locale.ROOT);
		authorizeRoomMember(accessor, roomCode, true);
	}

	/**
	 * Gate client SEND to room-scoped app destinations (feed today).
	 * Example: {@code /app/rooms/{code}/feed}.
	 */
	private void authorizeSend(StompHeaderAccessor accessor) {
		String destination = accessor.getDestination();
		if (destination == null || !destination.startsWith("/app/rooms/")) {
			return;
		}
		String rest = destination.substring("/app/rooms/".length());
		int slash = rest.indexOf('/');
		String roomCode = (slash < 0 ? rest : rest.substring(0, slash)).trim().toLowerCase(java.util.Locale.ROOT);
		if (roomCode.isBlank() || roomCode.contains("/")) {
			throw new ForbiddenException("Invalid room destination");
		}
		authorizeRoomMember(accessor, roomCode, false);
	}

	private void authorizeRoomMember(StompHeaderAccessor accessor, String roomCode, boolean stashForPresence) {
		if (roomCode.isBlank() || roomCode.contains("/")) {
			throw new ForbiddenException("Invalid room topic");
		}
		Actor actor = currentActor(accessor);
		Long roomId = roomCodeResolver.requireRoomId(roomCode);
		if (!roomPresence.isMember(roomId, actor)) {
			throw new ForbiddenException("Not a member of this room");
		}
		if (!stashForPresence) {
			return;
		}
		Map<String, Object> attrs = accessor.getSessionAttributes();
		if (attrs != null) {
			attrs.put(ATTR_ROOM_ID, roomId);
			attrs.put(ATTR_ROOM_CODE, roomCode);
			attrs.put(ATTR_ACTOR, actor);
		}
	}

	/** websoc8 — Detach presence when client unsubscribes or sends DISCONNECT. */
	private void handleDetach(StompHeaderAccessor accessor) {
		Map<String, Object> attrs = accessor.getSessionAttributes();
		if (attrs == null) {
			return;
		}
		Object roomId = attrs.get(ATTR_ROOM_ID);
		Object actor = attrs.get(ATTR_ACTOR);
		if (roomId instanceof Long id && actor instanceof Actor present) {
			roomPresence.detach(id, present, accessor.getSessionId());
			attrs.remove(ATTR_ROOM_ID);
			attrs.remove(ATTR_ROOM_CODE);
		}
	}

	private Actor currentActor(StompHeaderAccessor accessor) {
		Map<String, Object> attrs = accessor.getSessionAttributes();
		if (attrs != null && attrs.get(ATTR_ACTOR) instanceof Actor actor) {
			return actor;
		}
		Principal user = accessor.getUser();
		if (user instanceof ActorPrincipal principal) {
			return principal.actor();
		}
		return wsActorResolver.resolve(accessor);
	}

	public record ActorPrincipal(Actor actor) implements Principal {
		@Override
		public String getName() {
			return actor.rateLimitKey();
		}
	}
}
