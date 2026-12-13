package com.palashvishwas.games.spring_bluff.room.adapter.in.event;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.palashvishwas.games.spring_bluff.feed.application.result.FeedRealtimeEvent;
import com.palashvishwas.games.spring_bluff.game.application.result.GameRealtimeEvent;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomIdleTtlPort;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomRealtimeEvent;

/**
 * Renews room idle TTL on meaningful activity; cancels when the room closes.
 */
@Component
public class RoomIdleActivityListener {

	private final RoomIdleTtlPort idleTtl;

	public RoomIdleActivityListener(RoomIdleTtlPort idleTtl) {
		this.idleTtl = idleTtl;
	}

	@EventListener
	public void onRoomEvent(RoomRealtimeEvent event) {
		if (event == null || event.roomCode() == null) {
			return;
		}
		if (RoomRealtimeEvent.ROOM_CLOSED.equals(event.type())) {
			idleTtl.cancel(event.roomCode());
			return;
		}
		if (isRoomActivity(event.type())) {
			idleTtl.touch(event.roomCode());
		}
	}

	@EventListener
	public void onGameEvent(GameRealtimeEvent event) {
		if (event == null || event.roomCode() == null) {
			return;
		}
		idleTtl.touch(event.roomCode());
	}

	@EventListener
	public void onFeedEvent(FeedRealtimeEvent event) {
		if (event == null || event.roomCode() == null) {
			return;
		}
		// User feed items only — system lines already follow room/game events.
		if (FeedRealtimeEvent.FEED_ITEM_ADDED.equals(event.type())) {
			idleTtl.touch(event.roomCode());
		}
	}

	private static boolean isRoomActivity(String type) {
		return switch (type) {
			case RoomRealtimeEvent.MEMBER_JOINED,
					RoomRealtimeEvent.MEMBER_LEFT,
					RoomRealtimeEvent.ADMIN_CHANGED,
					RoomRealtimeEvent.ROOM_UPDATED -> true;
			default -> false;
		};
	}
}
