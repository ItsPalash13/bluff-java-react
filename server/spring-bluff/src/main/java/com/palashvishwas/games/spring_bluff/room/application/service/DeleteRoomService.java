package com.palashvishwas.games.spring_bluff.room.application.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.palashvishwas.games.spring_bluff.authorization.domain.PermissionCodes;
import com.palashvishwas.games.spring_bluff.platform.exception.NotFoundException;
import com.palashvishwas.games.spring_bluff.room.application.command.RoomActorCommand;
import com.palashvishwas.games.spring_bluff.room.application.port.in.DeleteRoomUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomMemberRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomRepository;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;

@Service
public class DeleteRoomService implements DeleteRoomUseCase {

	private final RoomPermissionService roomPermissionService;
	private final RoomRepository roomRepository;
	private final RoomMemberRepository roomMemberRepository;

	public DeleteRoomService(
			RoomPermissionService roomPermissionService,
			RoomRepository roomRepository,
			RoomMemberRepository roomMemberRepository) {
		this.roomPermissionService = roomPermissionService;
		this.roomRepository = roomRepository;
		this.roomMemberRepository = roomMemberRepository;
	}

	@Override
	@Transactional
	public void delete(RoomActorCommand command) {
		roomPermissionService.requireGlobal(command.actorUserId(), PermissionCodes.DELETE_ROOMS);
		Room room = roomRepository.findById(command.roomId())
				.orElseThrow(() -> new NotFoundException("Room not found"));
		roomMemberRepository.deleteByRoomId(room.getId());
		roomRepository.save(room.markDeleted());
	}
}
