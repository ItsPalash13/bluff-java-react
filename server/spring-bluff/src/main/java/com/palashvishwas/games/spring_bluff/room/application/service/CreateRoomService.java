package com.palashvishwas.games.spring_bluff.room.application.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.palashvishwas.games.spring_bluff.authorization.domain.PermissionCodes;
import com.palashvishwas.games.spring_bluff.room.application.command.CreateRoomCommand;
import com.palashvishwas.games.spring_bluff.room.application.port.in.CreateRoomUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomMemberRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomRepository;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomView;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMember;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMemberRole;

@Service
public class CreateRoomService implements CreateRoomUseCase {

	private final RoomPermissionService roomPermissionService;
	private final RoomRepository roomRepository;
	private final RoomMemberRepository roomMemberRepository;
	private final RoomCodeGenerator roomCodeGenerator;

	public CreateRoomService(
			RoomPermissionService roomPermissionService,
			RoomRepository roomRepository,
			RoomMemberRepository roomMemberRepository,
			RoomCodeGenerator roomCodeGenerator) {
		this.roomPermissionService = roomPermissionService;
		this.roomRepository = roomRepository;
		this.roomMemberRepository = roomMemberRepository;
		this.roomCodeGenerator = roomCodeGenerator;
	}

	@Override
	@Transactional
	public RoomView create(CreateRoomCommand command) {
		roomPermissionService.requireGlobal(command.actorUserId(), PermissionCodes.CREATE_ROOM);

		String code = nextUniqueCode();
		Room saved = roomRepository.save(Room.create(code, command.actorUserId()));
		roomMemberRepository.save(RoomMember.join(saved.getId(), command.actorUserId(), RoomMemberRole.ROOM_ADMIN));
		return RoomView.from(saved);
	}

	private String nextUniqueCode() {
		for (int attempt = 0; attempt < 20; attempt++) {
			String code = roomCodeGenerator.next();
			if (!roomRepository.existsByCode(code)) {
				return code;
			}
		}
		throw new IllegalStateException("Unable to generate unique room code");
	}
}
