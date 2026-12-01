package com.palashvishwas.games.spring_bluff.room.application.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.palashvishwas.games.spring_bluff.authorization.domain.PermissionCodes;
import com.palashvishwas.games.spring_bluff.platform.exception.NotFoundException;
import com.palashvishwas.games.spring_bluff.room.application.command.RoomActorCommand;
import com.palashvishwas.games.spring_bluff.room.application.port.in.LockRoomUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomRepository;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomView;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;

@Service
public class LockRoomService implements LockRoomUseCase {

	private final RoomPermissionService roomPermissionService;
	private final RoomRepository roomRepository;

	public LockRoomService(RoomPermissionService roomPermissionService, RoomRepository roomRepository) {
		this.roomPermissionService = roomPermissionService;
		this.roomRepository = roomRepository;
	}

	@Override
	@Transactional
	public RoomView lock(RoomActorCommand command) {
		roomPermissionService.requireInRoom(command.actorUserId(), command.roomId(), PermissionCodes.LOCK_ROOM);
		Room room = requireRoom(command.roomId());
		return RoomView.from(roomRepository.save(room.lock()));
	}

	@Override
	@Transactional
	public RoomView unlock(RoomActorCommand command) {
		roomPermissionService.requireInRoom(command.actorUserId(), command.roomId(), PermissionCodes.UNLOCK_ROOM);
		Room room = requireRoom(command.roomId());
		return RoomView.from(roomRepository.save(room.unlock()));
	}

	private Room requireRoom(Long roomId) {
		return roomRepository.findById(roomId)
				.orElseThrow(() -> new NotFoundException("Room not found"));
	}
}
