package com.palashvishwas.games.spring_bluff.room.adapter.in.web.response;

import java.util.List;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomDetailView;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomView;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomStatus;

public class RoomResponse {

	private String code;
	private boolean locked;
	private RoomStatus status;
	private boolean admin;
	private long revision;
	private List<MemberResponse> members;

	public RoomResponse() {
	}

	public RoomResponse(
			String code,
			boolean locked,
			RoomStatus status,
			boolean admin,
			long revision,
			List<MemberResponse> members) {
		this.code = code;
		this.locked = locked;
		this.status = status;
		this.admin = admin;
		this.revision = revision;
		this.members = members;
	}

	public static RoomResponse from(RoomView view, Actor viewer) {
		boolean admin = viewer != null && viewer.equals(view.admin());
		List<MemberResponse> members = view.members() == null
				? List.of()
				: view.members().stream().map(MemberResponse::from).toList();
		return new RoomResponse(view.code(), view.locked(), view.status(), admin, view.revision(), members);
	}

	public static RoomResponse from(RoomDetailView detail, Actor viewer) {
		return from(RoomView.from(detail), viewer);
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

	public long getRevision() {
		return revision;
	}

	public List<MemberResponse> getMembers() {
		return members;
	}
}
