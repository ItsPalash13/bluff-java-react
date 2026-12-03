package com.palashvishwas.games.spring_bluff.room.application.service;

import org.springframework.stereotype.Service;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.auth.authorization.domain.PermissionCodes;
import com.palashvishwas.games.spring_bluff.platform.exception.NotFoundException;
import com.palashvishwas.games.spring_bluff.room.application.port.in.GetRoomUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomStatePort;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomDetailView;

@Service
public class GetRoomService implements GetRoomUseCase {

	private final RoomPermissionService roomPermissionService;
	private final RoomRepository roomRepository;
	private final RoomStatePort roomState;

	public GetRoomService(
			RoomPermissionService roomPermissionService,
			RoomRepository roomRepository,
			RoomStatePort roomState) {
		this.roomPermissionService = roomPermissionService;
		this.roomRepository = roomRepository;
		this.roomState = roomState;
	}

	@Override
	public RoomDetailView getForMember(Long roomId, Actor actor) {
		roomPermissionService.requireInRoom(actor, roomId, PermissionCodes.LEAVE_ROOM);
		roomRepository.findById(roomId).orElseThrow(() -> new NotFoundException("Room not found"));
		return roomState.detailView(roomId);
	}
}
