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
import com.palashvishwas.games.spring_bluff.room.application.support.RoomLockRegistry;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;

@Service
public class LockRoomService implements LockRoomUseCase {

	private final RoomPermissionService roomPermissionService;
	private final RoomRepository roomRepository;
	private final RoomStatePort roomState;
	private final RoomEventPublisher eventPublisher;
	private final RoomLockRegistry roomLocks;

	public LockRoomService(
			RoomPermissionService roomPermissionService,
			RoomRepository roomRepository,
			RoomStatePort roomState,
			RoomEventPublisher eventPublisher,
			RoomLockRegistry roomLocks) {
		this.roomPermissionService = roomPermissionService;
		this.roomRepository = roomRepository;
		this.roomState = roomState;
		this.eventPublisher = eventPublisher;
		this.roomLocks = roomLocks;
	}

	@Override
	public RoomView lock(RoomActorCommand command) {
		roomPermissionService.requireInRoom(command.actor(), command.roomId(), PermissionCodes.LOCK_ROOM);
		return mutate(command.roomId(), Room::lock);
	}

	@Override
	public RoomView unlock(RoomActorCommand command) {
		roomPermissionService.requireInRoom(command.actor(), command.roomId(), PermissionCodes.UNLOCK_ROOM);
		return mutate(command.roomId(), Room::unlock);
	}

	private RoomView mutate(Long roomId, java.util.function.UnaryOperator<Room> change) {
		LockOutcome outcome = roomLocks.execute(roomId, () -> {
			Room room = roomRepository.findById(roomId)
					.orElseThrow(() -> new NotFoundException("Room not found"));
			Room saved = roomRepository.save(change.apply(room));
			long revision = roomState.bumpRevision(saved.getId());
			RoomDetailView detail = roomState.detailView(saved.getId());
			return new LockOutcome(saved.getCode(), revision, detail);
		});
		eventPublisher.publish(RoomRealtimeEvent.roomUpdated(outcome.roomCode(), outcome.revision(), outcome.detail()));
		return RoomView.from(outcome.detail());
	}

	private record LockOutcome(String roomCode, long revision, RoomDetailView detail) {
	}
}
