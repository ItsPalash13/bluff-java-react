package com.palashvishwas.games.spring_bluff.room.application.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomEventPublisher;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomMemberRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomStatePort;
import com.palashvishwas.games.spring_bluff.room.application.result.MemberView;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomDetailView;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomRealtimeEvent;
import com.palashvishwas.games.spring_bluff.room.application.support.RoomLockRegistry;
import com.palashvishwas.games.spring_bluff.room.domain.model.MemberLeaveReason;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMember;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMemberRole;

@Service
public class MemberRemovalService {

	private final RoomStatePort roomState;
	private final RoomRepository roomRepository;
	private final RoomMemberRepository roomMemberRepository;
	private final RoomEventPublisher eventPublisher;
	private final RoomLockRegistry roomLocks;

	public MemberRemovalService(
			RoomStatePort roomState,
			RoomRepository roomRepository,
			RoomMemberRepository roomMemberRepository,
			RoomEventPublisher eventPublisher,
			RoomLockRegistry roomLocks) {
		this.roomState = roomState;
		this.roomRepository = roomRepository;
		this.roomMemberRepository = roomMemberRepository;
		this.eventPublisher = eventPublisher;
		this.roomLocks = roomLocks;
	}

	/**
	 * Deletes membership under the per-room lock, then publishes events after release
	 * so game listeners cannot deadlock against room mutations.
	 */
	public void remove(Long roomId, Actor target, MemberLeaveReason reason) {
		List<RoomRealtimeEvent> events = roomLocks.execute(roomId, () -> removeUnderLock(roomId, target, reason));
		for (RoomRealtimeEvent event : events) {
			eventPublisher.publish(event);
		}
	}

	private List<RoomRealtimeEvent> removeUnderLock(Long roomId, Actor target, MemberLeaveReason reason) {
		if (reason == MemberLeaveReason.GRACE_EXPIRED && roomState.isOnline(roomId, target)) {
			return List.of();
		}

		Room room = roomRepository.findById(roomId).orElse(null);
		if (room == null) {
			return List.of();
		}
		MemberView leftMember = roomState.memberView(roomId, target).orElse(null);
		if (leftMember == null) {
			return List.of();
		}

		roomState.cancelGrace(roomId, target);
		roomMemberRepository.deleteByRoomIdAndActor(roomId, target);

		List<RoomRealtimeEvent> events = new ArrayList<>();
		boolean wasAdmin = room.getAdmin().equals(target);
		if (roomMemberRepository.findByRoomId(roomId).isEmpty()) {
			long revision = roomState.bumpRevision(roomId);
			String code = room.getCode();
			roomRepository.save(room.markDeleted());
			events.add(RoomRealtimeEvent.roomClosed(code, revision));
			return events;
		}

		Room updatedRoom = room;
		MemberView newAdminView = null;
		if (wasAdmin) {
			RoomMember oldest = roomState.findOldestMember(roomId).orElseThrow();
			RoomMember promoted = roomMemberRepository.save(oldest.withRole(RoomMemberRole.ROOM_ADMIN));
			updatedRoom = roomRepository.save(room.withAdmin(promoted.getActor()));
			newAdminView = roomState.toMemberView(promoted, roomState.isOnline(roomId, promoted.getActor()));
		}

		long revision = roomState.bumpRevision(roomId);
		RoomDetailView detail = roomState.detailView(roomId);
		events.add(RoomRealtimeEvent.memberLeft(
				updatedRoom.getCode(),
				revision,
				leftMember,
				reason.name(),
				detail));
		if (newAdminView != null) {
			events.add(RoomRealtimeEvent.adminChanged(
					updatedRoom.getCode(),
					revision,
					newAdminView,
					detail));
		}
		return events;
	}
}
