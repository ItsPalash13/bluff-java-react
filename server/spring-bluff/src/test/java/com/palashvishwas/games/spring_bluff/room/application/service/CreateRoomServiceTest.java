package com.palashvishwas.games.spring_bluff.room.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.UserActor;
import com.palashvishwas.games.spring_bluff.auth.authorization.domain.PermissionCodes;
import com.palashvishwas.games.spring_bluff.platform.exception.ForbiddenException;
import com.palashvishwas.games.spring_bluff.room.application.command.CreateRoomCommand;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomIdleTtlPort;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomMemberRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomStatePort;
import com.palashvishwas.games.spring_bluff.room.application.result.MemberView;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomDetailView;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomView;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMember;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMemberRole;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomStatus;

@ExtendWith(MockitoExtension.class)
class CreateRoomServiceTest {

	@Mock
	private RoomPermissionService roomPermissionService;

	@Mock
	private RoomRepository roomRepository;

	@Mock
	private RoomMemberRepository roomMemberRepository;

	@Mock
	private RoomCodeGenerator roomCodeGenerator;

	@Mock
	private RoomStatePort roomState;

	@Mock
	private RoomIdleTtlPort idleTtl;

	@InjectMocks
	private CreateRoomService service;

	@Test
	void createPersistsRoomAndAdminMembership() {
		UserActor actor = UserActor.of(42L);
		when(roomCodeGenerator.next()).thenReturn("ABCDEF");
		when(roomRepository.existsByCode("ABCDEF")).thenReturn(false);
		Room saved = Room.restore(10L, "ABCDEF", "ABCDEF", actor, false,
				RoomStatus.OPEN,
				java.time.Instant.parse("2026-01-01T00:00:00Z"),
				java.time.Instant.parse("2026-01-01T00:00:00Z"));
		when(roomRepository.save(any(Room.class))).thenReturn(saved);
		RoomMember admin = RoomMember.restore(1L, 10L, actor, RoomMemberRole.ROOM_ADMIN, "Host",
				java.time.Instant.parse("2026-01-01T00:00:00Z"));
		when(roomMemberRepository.insert(any(RoomMember.class))).thenReturn(admin);
		when(roomState.bumpRevision(10L)).thenReturn(1L);
		RoomDetailView detail = new RoomDetailView(
				10L,
				"ABCDEF",
				actor,
				false,
				RoomStatus.OPEN,
				1L,
				List.of(new MemberView(actor, "Host", RoomMemberRole.ROOM_ADMIN, false,
						java.time.Instant.parse("2026-01-01T00:00:00Z"))));
		when(roomState.detailView(10L)).thenReturn(detail);

		RoomView view = service.create(new CreateRoomCommand(actor, "Host"));

		assertThat(view.id()).isEqualTo(10L);
		assertThat(view.code()).isEqualTo("ABCDEF");
		assertThat(view.members()).hasSize(1);
		verify(roomPermissionService).requireGlobal(actor, PermissionCodes.CREATE_ROOM);

		ArgumentCaptor<RoomMember> memberCaptor = ArgumentCaptor.forClass(RoomMember.class);
		verify(roomMemberRepository).insert(memberCaptor.capture());
		assertThat(memberCaptor.getValue().getRole()).isEqualTo(RoomMemberRole.ROOM_ADMIN);
		assertThat(memberCaptor.getValue().getActor()).isEqualTo(actor);
		assertThat(memberCaptor.getValue().getRoomId()).isEqualTo(10L);
		verify(idleTtl).touch("ABCDEF");
	}

	@Test
	void createDeniedWithoutPermission() {
		UserActor actor = UserActor.of(42L);
		doThrow(new ForbiddenException("Not allowed"))
				.when(roomPermissionService).requireGlobal(eq(actor), eq(PermissionCodes.CREATE_ROOM));

		assertThatThrownBy(() -> service.create(new CreateRoomCommand(actor)))
				.isInstanceOf(ForbiddenException.class);
	}
}
