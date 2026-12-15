package com.palashvishwas.games.spring_bluff.room.adapter.in.ws;

import java.security.Principal;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.ForbiddenException;
import com.palashvishwas.games.spring_bluff.platform.exception.NotFoundException;
import com.palashvishwas.games.spring_bluff.room.adapter.in.web.RoomCodeResolver;
import com.palashvishwas.games.spring_bluff.room.application.port.in.RoomPresencePort;

/**
 * websoc3 / websoc4 / websoc8 — Bouncer on inbound STOMP frames.
 * Does NOT add you to the topic (that's websoc5 in Spring's broker).
 * Presence attach is websoc6 ({@link RoomSessionSubscribeListener}), after the broker registers.
 * <p>
 * Room missing / not a member → STOMP {@code ERROR} on the outbound channel (closes the socket).
 * Throwing alone is unreliable on the async inbound executor.
 */
@Component
public class RoomSubscriptionInterceptor implements ChannelInterceptor {

	public static final String ATTR_ACTOR = "bluff.actor";
	public static final String ATTR_ROOM_ID = "bluff.roomId";
	public static final String ATTR_ROOM_CODE = "bluff.roomCode";

	/** Native STOMP header on ERROR frames; client uses this to exit without reconnecting. */
	public static final String HEADER_REASON = "bluff-reason";
	public static final String REASON_ROOM_GONE = "ROOM_GONE";
	public static final String REASON_NOT_MEMBER = "NOT_MEMBER";
	public static final String REASON_INVALID_TOPIC = "INVALID_TOPIC";

	private static final Logger log = LoggerFactory.getLogger(RoomSubscriptionInterceptor.class);

	private final WsActorResolver wsActorResolver;
	private final RoomCodeResolver roomCodeResolver;
	private final RoomPresencePort roomPresence;
	/** Lazy: broker config ↔ this interceptor would otherwise cycle at startup. */
	private final ObjectProvider<MessageChannel> clientOutboundChannel;

	public RoomSubscriptionInterceptor(
			WsActorResolver wsActorResolver,
			RoomCodeResolver roomCodeResolver,
			RoomPresencePort roomPresence,
			@Qualifier("clientOutboundChannel") ObjectProvider<MessageChannel> clientOutboundChannel) {
		this.wsActorResolver = wsActorResolver;
		this.roomCodeResolver = roomCodeResolver;
		this.roomPresence = roomPresence;
		this.clientOutboundChannel = clientOutboundChannel;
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
			return authorizeSubscribe(accessor, message);
		}
		// SEND to /app/... (e.g. feed) — membership gate before @MessageMapping
		if (StompCommand.SEND.equals(accessor.getCommand())) {
			return authorizeSend(accessor, message);
		}
		// websoc8 — polite leave of topic / STOMP disconnect
		if (StompCommand.UNSUBSCRIBE.equals(accessor.getCommand()) || StompCommand.DISCONNECT.equals(accessor.getCommand())) {
			handleDetach(accessor);
		}
		return message;
	}

	/** websoc4 — Membership gate + stash room on session for later attach/detach. */
	private Message<?> authorizeSubscribe(StompHeaderAccessor accessor, Message<?> message) {
		String destination = accessor.getDestination();
		if (destination == null || !destination.startsWith("/topic/rooms/")) {
			return message;
		}
		String roomCode = destination.substring("/topic/rooms/".length()).trim().toLowerCase(java.util.Locale.ROOT);
		return authorizeRoomMember(accessor, message, roomCode, true);
	}

	/**
	 * Gate client SEND to room-scoped app destinations (feed today).
	 * Example: {@code /app/rooms/{code}/feed}.
	 */
	private Message<?> authorizeSend(StompHeaderAccessor accessor, Message<?> message) {
		String destination = accessor.getDestination();
		if (destination == null || !destination.startsWith("/app/rooms/")) {
			return message;
		}
		String rest = destination.substring("/app/rooms/".length());
		int slash = rest.indexOf('/');
		String roomCode = (slash < 0 ? rest : rest.substring(0, slash)).trim().toLowerCase(java.util.Locale.ROOT);
		if (roomCode.isBlank() || roomCode.contains("/")) {
			return reject(accessor, REASON_INVALID_TOPIC, "Invalid room destination");
		}
		return authorizeRoomMember(accessor, message, roomCode, false);
	}

	private Message<?> authorizeRoomMember(
			StompHeaderAccessor accessor,
			Message<?> message,
			String roomCode,
			boolean stashForPresence) {
		if (roomCode.isBlank() || roomCode.contains("/")) {
			return reject(accessor, REASON_INVALID_TOPIC, "Invalid room topic");
		}
		try {
			Actor actor = currentActor(accessor);
			Long roomId = roomCodeResolver.requireRoomId(roomCode);
			if (!roomPresence.isMember(roomId, actor)) {
				return reject(accessor, REASON_NOT_MEMBER, "Not a member of this room");
			}
			if (stashForPresence) {
				Map<String, Object> attrs = accessor.getSessionAttributes();
				if (attrs != null) {
					attrs.put(ATTR_ROOM_ID, roomId);
					attrs.put(ATTR_ROOM_CODE, roomCode);
					attrs.put(ATTR_ACTOR, actor);
				}
			}
			return message;
		} catch (NotFoundException ex) {
			return reject(accessor, REASON_ROOM_GONE, ex.getMessage() != null && !ex.getMessage().isBlank()
					? ex.getMessage()
					: "No room found with that code. Check the code and try again.");
		} catch (ForbiddenException ex) {
			return reject(accessor, REASON_NOT_MEMBER, ex.getMessage() != null && !ex.getMessage().isBlank()
					? ex.getMessage()
					: "Not a member of this room");
		}
	}

	/**
	 * Explicit STOMP ERROR so the browser gets a frame (and the socket closes).
	 * Returning {@code null} drops the original SUBSCRIBE/SEND.
	 */
	private Message<?> reject(StompHeaderAccessor inbound, String reasonCode, String message) {
		String sessionId = inbound.getSessionId();
		log.info("Rejecting STOMP {} session={} reason={} message={}",
				inbound.getCommand(), sessionId, reasonCode, message);
		if (sessionId == null) {
			return null;
		}
		StompHeaderAccessor error = StompHeaderAccessor.create(StompCommand.ERROR);
		error.setSessionId(sessionId);
		error.setMessage(message);
		error.setNativeHeader(HEADER_REASON, reasonCode);
		error.setLeaveMutable(true);
		MessageChannel outbound = clientOutboundChannel.getIfAvailable();
		if (outbound != null) {
			outbound.send(MessageBuilder.createMessage(new byte[0], error.getMessageHeaders()));
		} else {
			log.warn("clientOutboundChannel unavailable; dropping STOMP reject reason={}", reasonCode);
		}
		return null;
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
