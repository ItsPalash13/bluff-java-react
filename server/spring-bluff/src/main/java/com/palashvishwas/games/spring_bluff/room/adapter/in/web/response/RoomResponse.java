package com.palashvishwas.games.spring_bluff.room.adapter.in.web.response;

import com.palashvishwas.games.spring_bluff.room.application.result.RoomView;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomStatus;

public class RoomResponse {

	private String code;
	private boolean locked;
	private RoomStatus status;
	private boolean admin;

	public RoomResponse() {
	}

	public RoomResponse(String code, boolean locked, RoomStatus status, boolean admin) {
		this.code = code;
		this.locked = locked;
		this.status = status;
		this.admin = admin;
	}

	public static RoomResponse from(RoomView view, Long viewerUserId) {
		boolean admin = viewerUserId != null && viewerUserId.equals(view.adminUserId());
		return new RoomResponse(view.code(), view.locked(), view.status(), admin);
	}

	public String getCode() {
		return code;
	}

	public boolean isLocked() {
		return locked;
	}

	public RoomStatus getStatus() {
		return status;
	}

	public boolean isAdmin() {
		return admin;
	}
}
