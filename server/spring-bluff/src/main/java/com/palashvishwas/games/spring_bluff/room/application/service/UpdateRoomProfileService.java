package com.palashvishwas.games.spring_bluff.room.application.service;

import org.springframework.stereotype.Service;

import com.palashvishwas.games.spring_bluff.auth.authorization.domain.PermissionCodes;
import com.palashvishwas.games.spring_bluff.platform.exception.NotFoundException;
import com.palashvishwas.games.spring_bluff.room.application.command.RoomActorCommand;
import com.palashvishwas.games.spring_bluff.room.application.port.in.UpdateRoomProfileUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomEventPublisher;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomMemberRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomStatePort;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomDetailView;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomRealtimeEvent;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomView;
import com.palashvishwas.games.spring_bluff.room.application.support.RoomLockRegistry;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMember;

@Service
public class UpdateRoomProfileService implements UpdateRoomProfileUseCase {

	private final RoomPermissionService roomPermissionService;
	private final RoomRepository roomRepository;
	private final RoomMemberRepository roomMemberRepository;
	private final RoomStatePort roomState;
	private final RoomEventPublisher eventPublisher;
	private final RoomLockRegistry roomLocks;

	public UpdateRoomProfileService(
			RoomPermissionService roomPermissionService,
			RoomRepository roomRepository,
			RoomMemberRepository roomMemberRepository,
			RoomStatePort roomState,
			RoomEventPublisher eventPublisher,
			RoomLockRegistry roomLocks) {
		this.roomPermissionService = roomPermissionService;
		this.roomRepository = roomRepository;
		this.roomMemberRepository = roomMemberRepository;
		this.roomState = roomState;
		this.eventPublisher = eventPublisher;
		this.roomLocks = roomLocks;
	}

	@Override
	public RoomView update(RoomActorCommand command) {
		roomPermissionService.requireInRoom(command.actor(), command.roomId(), PermissionCodes.LEAVE_ROOM);

		ProfileOutcome outcome = roomLocks.execute(command.roomId(), () -> {
			Room room = roomRepository.findById(command.roomId())
					.orElseThrow(() -> new NotFoundException("Room not found"));
			RoomMember member = roomMemberRepository.findByRoomIdAndActor(command.roomId(), command.actor())
					.orElseThrow(() -> new NotFoundException("Not a member of this room"));
			RoomMember updated = roomMemberRepository.save(
					member.withProfile(command.displayName(), command.avatarImageId()));
			long revision = roomState.bumpRevision(room.getId());
			RoomDetailView detail = roomState.detailView(room.getId());
			return new ProfileOutcome(room.getCode(), revision, detail, updated);
		});

		eventPublisher.publish(RoomRealtimeEvent.roomUpdated(
				outcome.roomCode(), outcome.revision(), outcome.detail()));
		return RoomView.from(outcome.detail());
	}

	private record ProfileOutcome(String roomCode, long revision, RoomDetailView detail, RoomMember member) {
	}
}
