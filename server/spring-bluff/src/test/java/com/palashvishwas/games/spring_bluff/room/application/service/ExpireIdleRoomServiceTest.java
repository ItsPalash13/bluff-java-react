package com.palashvishwas.games.spring_bluff.room.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.UserActor;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomEventPublisher;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomIdleTtlPort;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomMemberRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomStatePort;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomRealtimeEvent;
import com.palashvishwas.games.spring_bluff.room.application.support.RoomLockRegistry;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomStatus;

@ExtendWith(MockitoExtension.class)
class ExpireIdleRoomServiceTest {

	@Mock
	private RoomRepository roomRepository;
	@Mock
	private RoomMemberRepository roomMemberRepository;
	@Mock
	private RoomStatePort roomState;
	@Mock
	private RoomEventPublisher eventPublisher;
	@Mock
	private RoomIdleTtlPort idleTtl;

	private ExpireIdleRoomService service;

	@BeforeEach
	void setUp() {
		RoomLockRegistry locks = new RoomLockRegistry() {
			@Override
			public <T> T execute(Long roomId, Supplier<T> action) {
				return action.get();
			}
		};
		service = new ExpireIdleRoomService(
				roomRepository, roomMemberRepository, roomState, eventPublisher, locks, idleTtl);
	}

	@Test
	void expireDeletesOpenRoomAndPublishesClosed() {
		UserActor admin = UserActor.of(1L);
		Room room = Room.restore(
				10L, "ABCDEF", "ABCDEF", admin, false, RoomStatus.OPEN, Instant.now(), Instant.now());
		when(roomRepository.findByCode("ABCDEF")).thenReturn(Optional.of(room));
		when(roomRepository.findById(10L)).thenReturn(Optional.of(room));
		when(idleTtl.matchesGeneration("ABCDEF", 3L)).thenReturn(true);
		when(roomState.bumpRevision(10L)).thenReturn(9L);
		AtomicReference<Room> saved = new AtomicReference<>();
		when(roomRepository.save(any(Room.class))).thenAnswer(inv -> {
			saved.set(inv.getArgument(0));
			return inv.getArgument(0);
		});

		service.expire("abcdef", 3L);

		verify(roomMemberRepository).deleteByRoomId(10L);
		verify(idleTtl).cancel("ABCDEF");
		ArgumentCaptor<RoomRealtimeEvent> event = ArgumentCaptor.forClass(RoomRealtimeEvent.class);
		verify(eventPublisher).publish(event.capture());
		assertThat(event.getValue().type()).isEqualTo(RoomRealtimeEvent.ROOM_CLOSED);
		assertThat(saved.get().getStatus()).isEqualTo(RoomStatus.DELETED);
	}

	@Test
	void expireNoOpsWhenGenerationStale() {
		UserActor admin = UserActor.of(1L);
		Room room = Room.restore(
				10L, "ABCDEF", "ABCDEF", admin, false, RoomStatus.OPEN, Instant.now(), Instant.now());
		when(roomRepository.findByCode("ABCDEF")).thenReturn(Optional.of(room));
		when(idleTtl.matchesGeneration("ABCDEF", 1L)).thenReturn(false);

		service.expire("ABCDEF", 1L);

		verify(roomMemberRepository, never()).deleteByRoomId(any());
		verify(eventPublisher, never()).publish(any());
	}

	@Test
	void expireCancelsWhenRoomAlreadyGone() {
		when(roomRepository.findByCode("GONE")).thenReturn(Optional.empty());

		service.expire("GONE", 1L);

		verify(idleTtl).cancel(eq("GONE"));
		verify(eventPublisher, never()).publish(any());
	}
}
