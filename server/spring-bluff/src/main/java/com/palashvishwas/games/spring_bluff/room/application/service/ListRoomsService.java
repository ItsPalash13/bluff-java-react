package com.palashvishwas.games.spring_bluff.room.application.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.palashvishwas.games.spring_bluff.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.authorization.domain.PermissionCodes;
import com.palashvishwas.games.spring_bluff.room.application.port.in.ListRoomsUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomRepository;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomView;

@Service
public class ListRoomsService implements ListRoomsUseCase {

	private final RoomPermissionService roomPermissionService;
	private final RoomRepository roomRepository;

	public ListRoomsService(RoomPermissionService roomPermissionService, RoomRepository roomRepository) {
		this.roomPermissionService = roomPermissionService;
		this.roomRepository = roomRepository;
	}

	@Override
	@Transactional(readOnly = true)
	public List<RoomView> listFor(Actor actor) {
		if (roomPermissionService.hasGlobal(actor, PermissionCodes.VIEW_ALL_ROOMS)) {
			return roomRepository.findAllOpen().stream().map(RoomView::from).toList();
		}
		return roomRepository.findOpenByMember(actor).stream().map(RoomView::from).toList();
	}
}
