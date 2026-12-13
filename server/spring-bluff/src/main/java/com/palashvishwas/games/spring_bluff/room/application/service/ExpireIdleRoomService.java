package com.palashvishwas.games.spring_bluff.room.application.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.palashvishwas.games.spring_bluff.room.application.port.in.ExpireIdleRoomUseCase;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomEventPublisher;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomIdleTtlPort;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomMemberRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomStatePort;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomRealtimeEvent;
import com.palashvishwas.games.spring_bluff.room.application.support.RoomLockRegistry;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomStatus;

@Service
public class ExpireIdleRoomService implements ExpireIdleRoomUseCase {

	private static final Logger log = LoggerFactory.getLogger(ExpireIdleRoomService.class);

	private final RoomRepository roomRepository;
	private final RoomMemberRepository roomMemberRepository;
	private final RoomStatePort roomState;
	private final RoomEventPublisher eventPublisher;
	private final RoomLockRegistry roomLocks;
	private final RoomIdleTtlPort idleTtl;

	public ExpireIdleRoomService(
			RoomRepository roomRepository,
			RoomMemberRepository roomMemberRepository,
			RoomStatePort roomState,
			RoomEventPublisher eventPublisher,
			RoomLockRegistry roomLocks,
			RoomIdleTtlPort idleTtl) {
		this.roomRepository = roomRepository;
		this.roomMemberRepository = roomMemberRepository;
		this.roomState = roomState;
		this.eventPublisher = eventPublisher;
		this.roomLocks = roomLocks;
		this.idleTtl = idleTtl;
	}

	@Override
	public void expire(String roomCode, long expectedGeneration) {
		if (roomCode == null || roomCode.isBlank()) {
			return;
		}
		String code = roomCode.trim().toLowerCase(java.util.Locale.ROOT);
		Room room = roomRepository.findByCode(code).orElse(null);
		if (room == null || room.getStatus() != RoomStatus.OPEN) {
			idleTtl.cancel(code);
			return;
		}
		if (!idleTtl.matchesGeneration(code, expectedGeneration)) {
			return;
		}

		RoomRealtimeEvent closed = roomLocks.execute(room.getId(), () -> {
			Room current = roomRepository.findById(room.getId()).orElse(null);
			if (current == null || current.getStatus() != RoomStatus.OPEN) {
				return null;
			}
			if (!idleTtl.matchesGeneration(code, expectedGeneration)) {
				return null;
			}
			long revision = roomState.bumpRevision(current.getId());
			roomMemberRepository.deleteByRoomId(current.getId());
			roomRepository.save(current.markDeleted());
			idleTtl.cancel(code);
			log.info("Idle room expired code={} after TTL", code);
			return RoomRealtimeEvent.roomClosed(code, revision);
		});
		if (closed != null) {
			eventPublisher.publish(closed);
		}
	}
}
