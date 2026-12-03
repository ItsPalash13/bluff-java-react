package com.palashvishwas.games.spring_bluff.room.application.service;

import org.springframework.stereotype.Service;

import com.palashvishwas.games.spring_bluff.auth.authorization.domain.PermissionCodes;
import com.palashvishwas.games.spring_bluff.platform.exception.NotFoundException;
import com.palashvishwas.games.spring_bluff.room.application.command.RoomActorCommand;
import com.palashvishwas.games.spring_bluff.room.application.port.in.LockRoomUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomEventPublisher;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomStatePort;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomDetailView;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomRealtimeEvent;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomView;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;

@Service
public class LockRoomService implements LockRoomUseCase {

	private final RoomPermissionService roomPermissionService;
	private final RoomRepository roomRepository;
	private final RoomStatePort roomState;
	private final RoomEventPublisher eventPublisher;

	public LockRoomService(
			RoomPermissionService roomPermissionService,
			RoomRepository roomRepository,
			RoomStatePort roomState,
			RoomEventPublisher eventPublisher) {
		this.roomPermissionService = roomPermissionService;
		this.roomRepository = roomRepository;
		this.roomState = roomState;
		this.eventPublisher = eventPublisher;
	}

	@Override
	public RoomView lock(RoomActorCommand command) {
		roomPermissionService.requireInRoom(command.actor(), command.roomId(), PermissionCodes.LOCK_ROOM);
		Room room = roomRepository.findById(command.roomId())
				.orElseThrow(() -> new NotFoundException("Room not found"));
		Room saved = roomRepository.save(room.lock());
		long revision = roomState.bumpRevision(saved.getId());
		RoomDetailView detail = roomState.detailView(saved.getId());
		eventPublisher.publish(RoomRealtimeEvent.roomUpdated(saved.getCode(), revision, detail));
		return RoomView.from(detail);
	}

	@Override
	public RoomView unlock(RoomActorCommand command) {
		roomPermissionService.requireInRoom(command.actor(), command.roomId(), PermissionCodes.UNLOCK_ROOM);
		Room room = roomRepository.findById(command.roomId())
				.orElseThrow(() -> new NotFoundException("Room not found"));
		Room saved = roomRepository.save(room.unlock());
		long revision = roomState.bumpRevision(saved.getId());
		RoomDetailView detail = roomState.detailView(saved.getId());
		eventPublisher.publish(RoomRealtimeEvent.roomUpdated(saved.getCode(), revision, detail));
		return RoomView.from(detail);
	}
}
