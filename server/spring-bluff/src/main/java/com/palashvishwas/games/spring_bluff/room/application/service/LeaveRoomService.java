package com.palashvishwas.games.spring_bluff.room.application.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.palashvishwas.games.spring_bluff.authorization.domain.PermissionCodes;
import com.palashvishwas.games.spring_bluff.platform.exception.NotFoundException;
import com.palashvishwas.games.spring_bluff.room.application.command.RoomActorCommand;
import com.palashvishwas.games.spring_bluff.room.application.port.in.LeaveRoomUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomMemberRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomRepository;

@Service
public class LeaveRoomService implements LeaveRoomUseCase {

	private final RoomPermissionService roomPermissionService;
	private final RoomRepository roomRepository;
	private final RoomMemberRepository roomMemberRepository;

	public LeaveRoomService(
			RoomPermissionService roomPermissionService,
			RoomRepository roomRepository,
			RoomMemberRepository roomMemberRepository) {
		this.roomPermissionService = roomPermissionService;
		this.roomRepository = roomRepository;
		this.roomMemberRepository = roomMemberRepository;
	}

	@Override
	@Transactional
	public void leave(RoomActorCommand command) {
		roomPermissionService.requireInRoom(command.actorUserId(), command.roomId(), PermissionCodes.LEAVE_ROOM);
		roomRepository.findById(command.roomId())
				.orElseThrow(() -> new NotFoundException("Room not found"));
		if (!roomMemberRepository.existsByRoomIdAndUserId(command.roomId(), command.actorUserId())) {
			throw new NotFoundException("Not a member of this room");
		}
		roomMemberRepository.deleteByRoomIdAndUserId(command.roomId(), command.actorUserId());
	}
}
