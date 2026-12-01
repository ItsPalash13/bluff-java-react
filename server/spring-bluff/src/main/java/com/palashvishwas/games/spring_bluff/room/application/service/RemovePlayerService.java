package com.palashvishwas.games.spring_bluff.room.application.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.palashvishwas.games.spring_bluff.authorization.domain.PermissionCodes;
import com.palashvishwas.games.spring_bluff.platform.exception.NotFoundException;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;
import com.palashvishwas.games.spring_bluff.room.application.command.RemovePlayerCommand;
import com.palashvishwas.games.spring_bluff.room.application.port.in.RemovePlayerUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomMemberRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomRepository;

@Service
public class RemovePlayerService implements RemovePlayerUseCase {

	private final RoomPermissionService roomPermissionService;
	private final RoomRepository roomRepository;
	private final RoomMemberRepository roomMemberRepository;

	public RemovePlayerService(
			RoomPermissionService roomPermissionService,
			RoomRepository roomRepository,
			RoomMemberRepository roomMemberRepository) {
		this.roomPermissionService = roomPermissionService;
		this.roomRepository = roomRepository;
		this.roomMemberRepository = roomMemberRepository;
	}

	@Override
	@Transactional
	public void remove(RemovePlayerCommand command) {
		roomPermissionService.requireInRoom(command.actorUserId(), command.roomId(), PermissionCodes.REMOVE_PLAYER);
		roomRepository.findById(command.roomId())
				.orElseThrow(() -> new NotFoundException("Room not found"));
		if (command.actorUserId().equals(command.targetUserId())) {
			throw new ValidationException("Cannot remove yourself; leave the room instead");
		}
		if (!roomMemberRepository.existsByRoomIdAndUserId(command.roomId(), command.targetUserId())) {
			throw new NotFoundException("Target user is not in this room");
		}
		roomMemberRepository.deleteByRoomIdAndUserId(command.roomId(), command.targetUserId());
	}
}
