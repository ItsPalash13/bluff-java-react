package com.palashvishwas.games.spring_bluff.room.application.service;

import org.springframework.stereotype.Service;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomEventPublisher;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomMemberRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomStatePort;
import com.palashvishwas.games.spring_bluff.room.application.result.MemberView;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomDetailView;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomRealtimeEvent;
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

	public MemberRemovalService(
			RoomStatePort roomState,
			RoomRepository roomRepository,
			RoomMemberRepository roomMemberRepository,
			RoomEventPublisher eventPublisher) {
		this.roomState = roomState;
		this.roomRepository = roomRepository;
		this.roomMemberRepository = roomMemberRepository;
		this.eventPublisher = eventPublisher;
	}

	public synchronized void remove(Long roomId, Actor target, MemberLeaveReason reason) {
		Room room = roomRepository.findById(roomId).orElse(null);
		if (room == null) {
			return;
		}
		MemberView leftMember = roomState.memberView(roomId, target).orElse(null);
		if (leftMember == null) {
			return;
		}
		roomState.cancelGrace(roomId, target);
		roomMemberRepository.deleteByRoomIdAndActor(roomId, target);

		boolean wasAdmin = room.getAdmin().equals(target);
		if (roomMemberRepository.findByRoomId(roomId).isEmpty()) {
			long revision = roomState.bumpRevision(roomId);
			String code = room.getCode();
			roomRepository.save(room.markDeleted());
			eventPublisher.publish(RoomRealtimeEvent.roomClosed(code, revision));
			return;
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
		eventPublisher.publish(RoomRealtimeEvent.memberLeft(
				updatedRoom.getCode(),
				revision,
				leftMember,
				reason.name(),
				detail));
		if (newAdminView != null) {
			eventPublisher.publish(RoomRealtimeEvent.adminChanged(
					updatedRoom.getCode(),
					revision,
					newAdminView,
					detail));
		}
	}
}
