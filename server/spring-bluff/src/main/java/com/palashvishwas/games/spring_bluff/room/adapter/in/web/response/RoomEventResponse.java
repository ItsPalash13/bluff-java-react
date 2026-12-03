package com.palashvishwas.games.spring_bluff.room.adapter.in.web.response;

import com.palashvishwas.games.spring_bluff.room.application.result.RoomRealtimeEvent;

public class RoomEventResponse {

	private String type;
	private String roomCode;
	private long revision;
	private MemberResponse member;
	private MemberResponse admin;
	private RoomResponse room;
	private String reason;

	public RoomEventResponse() {
	}

	public static RoomEventResponse from(RoomRealtimeEvent event) {
		RoomEventResponse response = new RoomEventResponse();
		response.type = event.type();
		response.roomCode = event.roomCode();
		response.revision = event.revision();
		response.member = event.member() == null ? null : MemberResponse.from(event.member());
		response.admin = event.admin() == null ? null : MemberResponse.from(event.admin());
		response.room = event.room() == null ? null : RoomResponse.from(event.room(), null);
		response.reason = event.reason();
		return response;
	}

	public String getType() {
		return type;
	}

	public String getRoomCode() {
		return roomCode;
	}

	public long getRevision() {
		return revision;
	}

	public MemberResponse getMember() {
		return member;
	}

	public MemberResponse getAdmin() {
		return admin;
	}

	public RoomResponse getRoom() {
		return room;
	}

	public String getReason() {
		return reason;
	}
}
