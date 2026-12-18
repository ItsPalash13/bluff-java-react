package com.palashvishwas.games.spring_bluff.room.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.UserActor;
import com.palashvishwas.games.spring_bluff.room.adapter.out.memory.InMemoryRoomStore;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomEventPublisher;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomRepository;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomRealtimeEvent;
import com.palashvishwas.games.spring_bluff.room.application.support.RoomLockRegistry;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMember;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMemberRole;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomStatus;

/**
 * Presence races: an old socket's late disconnect must not invalidate a newer connection.
 */
@ExtendWith(MockitoExtension.class)
class RoomPresenceServiceTest {

	private static final Instant T = Instant.parse("2026-01-01T00:00:00Z");
	private static final Long ROOM_ID = 10L;
	private static final String CODE = "abcdef";
	private static final String SOCKET_A = "connection-101";
	private static final String SOCKET_B = "connection-102";

	@Mock
	private RoomRepository roomRepository;
	@Mock
	private MemberRemovalService memberRemovalService;
	@Mock
	private RoomEventPublisher eventPublisher;

	private InMemoryRoomStore roomState;
	private RoomPresenceService service;
	private final UserActor actor = UserActor.of(1L);

	@BeforeEach
	void setUp() {
		roomState = new InMemoryRoomStore();
		Room room = Room.restore(ROOM_ID, CODE, CODE, actor, false, RoomStatus.OPEN, T, T);
		roomState.putRoom(room);
		roomState.saveMember(RoomMember.join(ROOM_ID, actor, RoomMemberRole.PLAYER, "Palash"));
		when(roomRepository.findById(ROOM_ID)).thenReturn(Optional.of(room));

		service = new RoomPresenceService(
				roomState,
				roomRepository,
				memberRemovalService,
				eventPublisher,
				new RoomLockRegistry());
	}

	@Test
	void lateDetachOfSocketADoesNotMarkOfflineOrDisconnectWhenSocketBConnected() {
		service.attach(ROOM_ID, actor, SOCKET_A);
		service.attach(ROOM_ID, actor, SOCKET_B);

		service.detach(ROOM_ID, actor, SOCKET_A);

		assertThat(roomState.isOnline(ROOM_ID, actor)).isTrue();
		assertThat(publishedTypes()).doesNotContain(RoomRealtimeEvent.MEMBER_DISCONNECTED);
	}

	@Test
	void lateDetachOfSocketAAfterBReplacedAKeepsOnlineAndDoesNotDisconnect() {
		service.attach(ROOM_ID, actor, SOCKET_A);
		service.detach(ROOM_ID, actor, SOCKET_A);
		assertThat(roomState.isOnline(ROOM_ID, actor)).isFalse();

		service.attach(ROOM_ID, actor, SOCKET_B);
		assertThat(roomState.isOnline(ROOM_ID, actor)).isTrue();
		assertThat(publishedTypes()).contains(RoomRealtimeEvent.MEMBER_RECONNECTED);

		List<String> beforeLateDetach = publishedTypes();
		service.detach(ROOM_ID, actor, SOCKET_A);

		assertThat(roomState.isOnline(ROOM_ID, actor)).isTrue();
		assertThat(publishedTypes()).isEqualTo(beforeLateDetach);
	}

	private List<String> publishedTypes() {
		ArgumentCaptor<RoomRealtimeEvent> captor = ArgumentCaptor.forClass(RoomRealtimeEvent.class);
		verify(eventPublisher, atLeastOnce()).publish(captor.capture());
		return captor.getAllValues().stream().map(RoomRealtimeEvent::type).toList();
	}
}
