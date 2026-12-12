package com.palashvishwas.games.spring_bluff.room.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.UserActor;
import com.palashvishwas.games.spring_bluff.platform.exception.ConflictException;
import com.palashvishwas.games.spring_bluff.room.application.command.RoomActorCommand;
import com.palashvishwas.games.spring_bluff.room.application.port.out.ActiveGameQuery;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomEventPublisher;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomMemberRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomStatePort;
import com.palashvishwas.games.spring_bluff.room.application.result.MemberView;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomDetailView;
import com.palashvishwas.games.spring_bluff.room.application.support.RoomLockRegistry;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMember;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMemberRole;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomStatus;

@ExtendWith(MockitoExtension.class)
class JoinRoomServiceTest {

	private static final Instant T = Instant.parse("2026-01-01T00:00:00Z");
	private static final Long ROOM_ID = 10L;

	@Mock
	private RoomPermissionService permissions;
	@Mock
	private RoomRepository roomRepository;
	@Mock
	private RoomMemberRepository memberRepository;
	@Mock
	private RoomStatePort roomState;
	@Mock
	private RoomEventPublisher eventPublisher;
	@Mock
	private RoomLockRegistry roomLocks;
	@Mock
	private ActiveGameQuery activeGameQuery;

	private JoinRoomService service;
	private final UserActor admin = UserActor.of(1L);
	private final UserActor joiner = UserActor.of(2L);

	@BeforeEach
	void setUp() {
		service = new JoinRoomService(
				permissions, roomRepository, memberRepository, roomState, eventPublisher, roomLocks, activeGameQuery);
		doAnswer(invocation -> {
			Supplier<?> action = invocation.getArgument(1);
			return action.get();
		}).when(roomLocks).execute(eq(ROOM_ID), any(Supplier.class));
	}

	private Room openRoom(boolean locked) {
		return Room.restore(ROOM_ID, "ABCDEF", "ABCDEF", admin, locked, RoomStatus.OPEN, T, T);
	}

	@Test
	void playerJoinBlockedWhenGameInProgress() {
		when(roomRepository.findById(ROOM_ID)).thenReturn(Optional.of(openRoom(false)));
		when(activeGameQuery.hasInProgressGame(ROOM_ID)).thenReturn(true);

		assertThatThrownBy(() -> service.joinAsPlayer(new RoomActorCommand(ROOM_ID, joiner, "Joiner")))
				.isInstanceOf(ConflictException.class)
				.hasMessageContaining("spectator");
		verify(memberRepository, never()).insert(any());
	}

	@Test
	void spectatorJoinAllowedWhenUnlockedEvenIfGameInProgress() {
		when(roomRepository.findById(ROOM_ID)).thenReturn(Optional.of(openRoom(false)));
		lenient().when(activeGameQuery.hasInProgressGame(ROOM_ID)).thenReturn(true);
		when(memberRepository.insert(any(RoomMember.class))).thenAnswer(inv -> {
			RoomMember m = inv.getArgument(0);
			return RoomMember.restore(99L, m.getRoomId(), m.getActor(), m.getRole(), m.getDisplayName(), T);
		});
		when(roomState.bumpRevision(ROOM_ID)).thenReturn(2L);
		MemberView memberView = new MemberView(joiner, "Joiner", RoomMemberRole.SPECTATOR, false, T);
		RoomDetailView detail = new RoomDetailView(
				ROOM_ID, "ABCDEF", admin, false, RoomStatus.OPEN, 2L, List.of(memberView));
		when(roomState.detailView(ROOM_ID)).thenReturn(detail);
		when(roomState.toMemberView(any(RoomMember.class), anyBoolean())).thenReturn(memberView);

		var view = service.joinAsSpectator(new RoomActorCommand(ROOM_ID, joiner, "Joiner"));

		assertThat(view.code()).isEqualTo("ABCDEF");
		verify(memberRepository).insert(any(RoomMember.class));
		verify(eventPublisher).publish(any());
	}

	@Test
	void spectatorJoinRejectedWhenLocked() {
		when(roomRepository.findById(ROOM_ID)).thenReturn(Optional.of(openRoom(true)));

		assertThatThrownBy(() -> service.joinAsSpectator(new RoomActorCommand(ROOM_ID, joiner, "Joiner")))
				.isInstanceOf(ConflictException.class)
				.hasMessageContaining("locked")
				.hasMessageContaining("unlock");
		verify(memberRepository, never()).insert(any());
	}
}
