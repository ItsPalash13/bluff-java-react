package com.palashvishwas.games.spring_bluff.room.application.service;

import org.springframework.stereotype.Service;

import com.palashvishwas.games.spring_bluff.auth.authorization.domain.PermissionCodes;
import com.palashvishwas.games.spring_bluff.platform.exception.NotFoundException;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;
import com.palashvishwas.games.spring_bluff.room.application.command.RemovePlayerCommand;
import com.palashvishwas.games.spring_bluff.room.application.port.in.RemovePlayerUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomMemberRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomRepository;
import com.palashvishwas.games.spring_bluff.room.domain.model.MemberLeaveReason;

@Service
public class RemovePlayerService implements RemovePlayerUseCase {

	private final RoomPermissionService roomPermissionService;
	private final RoomRepository roomRepository;
	private final RoomMemberRepository roomMemberRepository;
	private final MemberRemovalService memberRemovalService;

	public RemovePlayerService(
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
	public void remove(RemovePlayerCommand command) {
		roomPermissionService.requireInRoom(command.actor(), command.roomId(), PermissionCodes.REMOVE_PLAYER);
		roomRepository.findById(command.roomId())
				.orElseThrow(() -> new NotFoundException("Room not found"));
		if (command.actor().equals(command.target())) {
			throw new ValidationException("Cannot remove yourself; leave the room instead");
		}
		if (!roomMemberRepository.existsByRoomIdAndActor(command.roomId(), command.target())) {
			throw new NotFoundException("Target is not in this room");
		}
		memberRemovalService.remove(command.roomId(), command.target(), MemberLeaveReason.REMOVED);
	}
}
