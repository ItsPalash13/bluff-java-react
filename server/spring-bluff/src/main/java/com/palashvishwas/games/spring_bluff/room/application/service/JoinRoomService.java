package com.palashvishwas.games.spring_bluff.room.application.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.palashvishwas.games.spring_bluff.authorization.domain.PermissionCodes;
import com.palashvishwas.games.spring_bluff.platform.exception.ConflictException;
import com.palashvishwas.games.spring_bluff.platform.exception.NotFoundException;
import com.palashvishwas.games.spring_bluff.room.application.command.RoomActorCommand;
import com.palashvishwas.games.spring_bluff.room.application.port.in.JoinRoomUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomMemberRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomRepository;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomView;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMember;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMemberRole;

@Service
public class JoinRoomService implements JoinRoomUseCase {

	private final RoomPermissionService roomPermissionService;
	private final RoomRepository roomRepository;
	private final RoomMemberRepository roomMemberRepository;

	public JoinRoomService(
			RoomPermissionService roomPermissionService,
			RoomRepository roomRepository,
			RoomMemberRepository roomMemberRepository) {
		this.roomPermissionService = roomPermissionService;
		this.roomRepository = roomRepository;
		this.roomMemberRepository = roomMemberRepository;
	}

	@Override
	@Transactional
	public RoomView joinAsPlayer(RoomActorCommand command) {
		return join(command, PermissionCodes.JOIN_ROOM, RoomMemberRole.PLAYER);
	}

	@Override
	@Transactional
	public RoomView joinAsSpectator(RoomActorCommand command) {
		return join(command, PermissionCodes.JOIN_ROOM_AS_SPECTATOR, RoomMemberRole.SPECTATOR);
	}

	private RoomView join(RoomActorCommand command, String permission, RoomMemberRole role) {
		roomPermissionService.requireGlobal(command.actorUserId(), permission);
		Room room = roomRepository.findById(command.roomId())
				.orElseThrow(() -> new NotFoundException("Room not found"));
		room.ensureJoinable();
		if (roomMemberRepository.existsByRoomIdAndUserId(room.getId(), command.actorUserId())) {
			throw new ConflictException("Already in this room");
		}
		roomMemberRepository.save(RoomMember.join(room.getId(), command.actorUserId(), role));
		return RoomView.from(room);
	}
}
