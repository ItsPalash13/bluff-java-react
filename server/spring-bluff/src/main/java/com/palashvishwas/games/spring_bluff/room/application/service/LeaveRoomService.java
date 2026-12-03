package com.palashvishwas.games.spring_bluff.room.application.service;

import org.springframework.stereotype.Service;

import com.palashvishwas.games.spring_bluff.auth.authorization.domain.PermissionCodes;
import com.palashvishwas.games.spring_bluff.platform.exception.NotFoundException;
import com.palashvishwas.games.spring_bluff.room.application.command.RoomActorCommand;
import com.palashvishwas.games.spring_bluff.room.application.port.in.LeaveRoomUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomMemberRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomRepository;
import com.palashvishwas.games.spring_bluff.room.domain.model.MemberLeaveReason;

@Service
public class LeaveRoomService implements LeaveRoomUseCase {

	private final RoomPermissionService roomPermissionService;
	private final RoomRepository roomRepository;
	private final RoomMemberRepository roomMemberRepository;
	private final MemberRemovalService memberRemovalService;

	public LeaveRoomService(
			RoomPermissionService roomPermissionService,
			RoomRepository roomRepository,
			RoomMemberRepository roomMemberRepository,
			MemberRemovalService memberRemovalService) {
		this.roomPermissionService = roomPermissionService;
		this.roomRepository = roomRepository;
		this.roomMemberRepository = roomMemberRepository;
		this.memberRemovalService = memberRemovalService;
	}

	@Override
	public void leave(RoomActorCommand command) {
		roomPermissionService.requireInRoom(command.actor(), command.roomId(), PermissionCodes.LEAVE_ROOM);
		roomRepository.findById(command.roomId())
				.orElseThrow(() -> new NotFoundException("Room not found"));
		if (!roomMemberRepository.existsByRoomIdAndActor(command.roomId(), command.actor())) {
			throw new NotFoundException("Not a member of this room");
		}
		memberRemovalService.remove(command.roomId(), command.actor(), MemberLeaveReason.LEAVE);
	}
}
