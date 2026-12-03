package com.palashvishwas.games.spring_bluff.room.application.result;

public record RoomRealtimeEvent(
		String type,
		String roomCode,
		long revision,
		MemberView member,
		MemberView admin,
		RoomDetailView room,
		String reason) {

	public static final String MEMBER_JOINED = "MEMBER_JOINED";
	public static final String MEMBER_LEFT = "MEMBER_LEFT";
	public static final String MEMBER_DISCONNECTED = "MEMBER_DISCONNECTED";
	public static final String MEMBER_RECONNECTED = "MEMBER_RECONNECTED";
	public static final String ADMIN_CHANGED = "ADMIN_CHANGED";
	public static final String ROOM_UPDATED = "ROOM_UPDATED";
	public static final String ROOM_CLOSED = "ROOM_CLOSED";
	public static final String ROOM_SNAPSHOT = "ROOM_SNAPSHOT";

	public static RoomRealtimeEvent memberJoined(String roomCode, long revision, MemberView member, RoomDetailView room) {
		return new RoomRealtimeEvent(MEMBER_JOINED, roomCode, revision, member, null, room, null);
	}

	public static RoomRealtimeEvent memberLeft(
			String roomCode,
			long revision,
			MemberView member,
			String reason,
			RoomDetailView room) {
		return new RoomRealtimeEvent(MEMBER_LEFT, roomCode, revision, member, null, room, reason);
	}

	public static RoomRealtimeEvent memberDisconnected(
			String roomCode,
			long revision,
			MemberView member,
			RoomDetailView room) {
		return new RoomRealtimeEvent(MEMBER_DISCONNECTED, roomCode, revision, member, null, room, null);
	}

	public static RoomRealtimeEvent memberReconnected(
			String roomCode,
			long revision,
			MemberView member,
			RoomDetailView room) {
		return new RoomRealtimeEvent(MEMBER_RECONNECTED, roomCode, revision, member, null, room, null);
	}

	public static RoomRealtimeEvent adminChanged(
			String roomCode,
			long revision,
			MemberView admin,
			RoomDetailView room) {
		return new RoomRealtimeEvent(ADMIN_CHANGED, roomCode, revision, null, admin, room, null);
	}

	public static RoomRealtimeEvent roomUpdated(String roomCode, long revision, RoomDetailView room) {
		return new RoomRealtimeEvent(ROOM_UPDATED, roomCode, revision, null, null, room, null);
	}

	public static RoomRealtimeEvent roomClosed(String roomCode, long revision) {
		return new RoomRealtimeEvent(ROOM_CLOSED, roomCode, revision, null, null, null, null);
	}

	public static RoomRealtimeEvent snapshot(String roomCode, long revision, RoomDetailView room) {
		return new RoomRealtimeEvent(ROOM_SNAPSHOT, roomCode, revision, null, null, room, null);
	}
}
