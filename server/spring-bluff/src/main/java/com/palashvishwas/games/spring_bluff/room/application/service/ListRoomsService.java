package com.palashvishwas.games.spring_bluff.room.application.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.auth.authorization.domain.PermissionCodes;
import com.palashvishwas.games.spring_bluff.room.application.port.in.ListRoomsUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomStatePort;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomView;

@Service
public class ListRoomsService implements ListRoomsUseCase {

	private final RoomPermissionService roomPermissionService;
	private final RoomRepository roomRepository;
	private final RoomStatePort roomState;

	public ListRoomsService(
			RoomPermissionService roomPermissionService,
			RoomRepository roomRepository,
			RoomStatePort roomState) {
		this.roomPermissionService = roomPermissionService;
		this.roomRepository = roomRepository;
		this.roomState = roomState;
	}

	@Override
	public List<RoomView> listFor(Actor actor) {
		List<com.palashvishwas.games.spring_bluff.room.domain.model.Room> rooms;
		if (roomPermissionService.hasGlobal(actor, PermissionCodes.VIEW_ALL_ROOMS)) {
			rooms = roomRepository.findAllOpen();
		} else {
			rooms = roomRepository.findOpenByMember(actor);
		}
		return rooms.stream()
				.map(room -> RoomView.from(roomState.detailView(room.getId())))
				.toList();
	}
}
