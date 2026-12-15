package com.palashvishwas.games.spring_bluff.room.application.service;

import org.springframework.stereotype.Service;

import com.palashvishwas.games.spring_bluff.auth.authorization.domain.PermissionCodes;
import com.palashvishwas.games.spring_bluff.platform.exception.ConflictException;
import com.palashvishwas.games.spring_bluff.platform.exception.NotFoundException;
import com.palashvishwas.games.spring_bluff.room.application.command.RoomActorCommand;
import com.palashvishwas.games.spring_bluff.room.application.port.in.JoinRoomUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.out.ActiveGameQuery;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomEventPublisher;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomMemberRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomStatePort;
import com.palashvishwas.games.spring_bluff.room.application.result.MemberView;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomDetailView;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomRealtimeEvent;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomView;
import com.palashvishwas.games.spring_bluff.room.application.support.RoomLockRegistry;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMember;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMemberRole;

@Service
public class JoinRoomService implements JoinRoomUseCase {

	private final RoomPermissionService roomPermissionService;
	private final RoomRepository roomRepository;
	private final RoomMemberRepository roomMemberRepository;
	private final RoomStatePort roomState;
	private final RoomEventPublisher eventPublisher;
	private final RoomLockRegistry roomLocks;
	private final ActiveGameQuery activeGameQuery;

	public JoinRoomService(
			RoomPermissionService roomPermissionService,
			RoomRepository roomRepository,
			RoomMemberRepository roomMemberRepository,
			RoomStatePort roomState,
			RoomEventPublisher eventPublisher,
			RoomLockRegistry roomLocks,
			ActiveGameQuery activeGameQuery) {
		this.roomPermissionService = roomPermissionService;
		this.roomRepository = roomRepository;
		this.roomMemberRepository = roomMemberRepository;
		this.roomState = roomState;
		this.eventPublisher = eventPublisher;
		this.roomLocks = roomLocks;
		this.activeGameQuery = activeGameQuery;
	}

	@Override
	public RoomView joinAsPlayer(RoomActorCommand command) {
		return join(command, PermissionCodes.JOIN_ROOM, RoomMemberRole.PLAYER);
	}

	@Override
	public RoomView joinAsSpectator(RoomActorCommand command) {
		return join(command, PermissionCodes.JOIN_ROOM_AS_SPECTATOR, RoomMemberRole.SPECTATOR);
	}

	private RoomView join(RoomActorCommand command, String permission, RoomMemberRole role) {
		roomPermissionService.requireGlobal(command.actor(), permission);

		JoinOutcome outcome = roomLocks.execute(command.roomId(), () -> {
			Room room = roomRepository.findById(command.roomId())
					.orElseThrow(() -> new NotFoundException(
							"No room found with that code. Check the code and try again."));
			room.ensureJoinable();
			if (role == RoomMemberRole.PLAYER && activeGameQuery.hasInProgressGame(room.getId())) {
				throw new ConflictException("Game already in progress — join as a spectator");
			}
			if (role == RoomMemberRole.PLAYER && seatedPlayers(room.getId()) >= Room.MAX_PLAYERS) {
				throw new ConflictException("Room is full");
			}
			RoomMember member = roomMemberRepository.insert(RoomMember.join(
					room.getId(),
					command.actor(),
					role,
					command.displayName(),
					command.avatarImageId()));
			long revision = roomState.bumpRevision(room.getId());
			RoomDetailView detail = roomState.detailView(room.getId());
			MemberView memberView = roomState.toMemberView(member, false);
			return new JoinOutcome(room.getCode(), revision, memberView, detail);
		});

		eventPublisher.publish(RoomRealtimeEvent.memberJoined(
				outcome.roomCode(), outcome.revision(), outcome.member(), outcome.detail()));
		return RoomView.from(outcome.detail());
	}

	private long seatedPlayers(Long roomId) {
		return roomMemberRepository.findByRoomId(roomId).stream()
				.filter(member -> member.getRole() != RoomMemberRole.SPECTATOR)
				.count();
	}

	private record JoinOutcome(String roomCode, long revision, MemberView member, RoomDetailView detail) {
	}
}
