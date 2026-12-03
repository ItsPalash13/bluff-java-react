package com.palashvishwas.games.spring_bluff.room.application.service;

import org.springframework.stereotype.Service;

import com.palashvishwas.games.spring_bluff.auth.authorization.domain.PermissionCodes;
import com.palashvishwas.games.spring_bluff.platform.exception.NotFoundException;
import com.palashvishwas.games.spring_bluff.room.application.command.RoomActorCommand;
import com.palashvishwas.games.spring_bluff.room.application.port.in.DeleteRoomUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomEventPublisher;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomMemberRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomStatePort;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomRealtimeEvent;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;

@Service
public class DeleteRoomService implements DeleteRoomUseCase {

	private final RoomPermissionService roomPermissionService;
	private final RoomRepository roomRepository;
	private final RoomMemberRepository roomMemberRepository;
	private final RoomStatePort roomState;
	private final RoomEventPublisher eventPublisher;

	public DeleteRoomService(
			RoomPermissionService roomPermissionService,
			RoomRepository roomRepository,
			RoomMemberRepository roomMemberRepository,
			RoomStatePort roomState,
			RoomEventPublisher eventPublisher) {
		this.roomPermissionService = roomPermissionService;
		this.roomRepository = roomRepository;
		this.roomMemberRepository = roomMemberRepository;
		this.roomState = roomState;
		this.eventPublisher = eventPublisher;
	}

	@Override
	public void delete(RoomActorCommand command) {
		roomPermissionService.requireGlobal(command.actor(), PermissionCodes.DELETE_ROOMS);
		Room room = roomRepository.findById(command.roomId())
				.orElseThrow(() -> new NotFoundException("Room not found"));
		long revision = roomState.bumpRevision(room.getId());
		String code = room.getCode();
		roomMemberRepository.deleteByRoomId(room.getId());
		roomRepository.save(room.markDeleted());
		eventPublisher.publish(RoomRealtimeEvent.roomClosed(code, revision));
	}
}
