package com.palashvishwas.games.spring_bluff.game.adapter.in.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.palashvishwas.games.spring_bluff.game.application.port.in.GameMembershipUseCase;
import com.palashvishwas.games.spring_bluff.room.application.result.MemberView;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomRealtimeEvent;

/**
 * Inbound adapter: room events → game membership use cases.
 * Room does not know about game; game listens (30s grace expiry arrives as {@code MEMBER_LEFT}).
 * Failures are logged and swallowed so room removal / presence never rolls back from game errors.
 */
@Component
public class GameRoomEventListener {

	private static final Logger log = LoggerFactory.getLogger(GameRoomEventListener.class);

	private final GameMembershipUseCase membership;

	public GameRoomEventListener(GameMembershipUseCase membership) {
		this.membership = membership;
	}

	@EventListener
	public void onRoomEvent(RoomRealtimeEvent event) {
		try {
			dispatch(event);
		} catch (RuntimeException ex) {
			log.error("Game failed to handle room event type={} room={}", event.type(), event.roomCode(), ex);
		}
	}

	private void dispatch(RoomRealtimeEvent event) {
		MemberView member = event.member();
		switch (event.type()) {
			case RoomRealtimeEvent.MEMBER_DISCONNECTED -> {
				if (member != null) {
					membership.playerDisconnected(event.roomCode(), member.actor());
				}
			}
			case RoomRealtimeEvent.MEMBER_RECONNECTED -> {
				if (member != null) {
					membership.playerReconnected(event.roomCode(), member.actor());
				}
			}
			case RoomRealtimeEvent.MEMBER_LEFT -> {
				if (member != null) {
					membership.playerLeft(event.roomCode(), member.actor(), event.reason());
				}
			}
			case RoomRealtimeEvent.ROOM_CLOSED -> membership.roomClosed(event.roomCode());
			default -> {
			}
		}
	}
}
