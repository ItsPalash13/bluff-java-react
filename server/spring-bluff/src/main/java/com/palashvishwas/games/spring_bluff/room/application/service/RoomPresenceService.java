package com.palashvishwas.games.spring_bluff.room.application.service;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import org.springframework.stereotype.Service;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.ForbiddenException;
import com.palashvishwas.games.spring_bluff.platform.exception.NotFoundException;
import com.palashvishwas.games.spring_bluff.room.application.port.in.RoomPresencePort;
import com.palashvishwas.games.spring_bluff.room.application.port.out.PresenceAttachResult;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomEventPublisher;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomStatePort;
import com.palashvishwas.games.spring_bluff.room.application.result.MemberView;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomDetailView;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomRealtimeEvent;
import com.palashvishwas.games.spring_bluff.room.domain.model.MemberLeaveReason;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;

import jakarta.annotation.PreDestroy;

/** websoc6 / websoc8 / websoc8.1 — Presence + grace (implements RoomPresencePort). */
@Service
public class RoomPresenceService implements RoomPresencePort {

	public static final long GRACE_SECONDS = 30L;

	private final RoomStatePort roomState;
	private final RoomRepository roomRepository;
	private final MemberRemovalService memberRemovalService;
	private final RoomEventPublisher eventPublisher;
	private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
		Thread t = new Thread(r, "room-presence-grace");
		t.setDaemon(true);
		return t;
	});

	public RoomPresenceService(
			RoomStatePort roomState,
			RoomRepository roomRepository,
			MemberRemovalService memberRemovalService,
			RoomEventPublisher eventPublisher) {
		this.roomState = roomState;
		this.roomRepository = roomRepository;
		this.memberRemovalService = memberRemovalService;
		this.eventPublisher = eventPublisher;
	}

	/** websoc6 — Online for this connectionId; publish via websoc6.1 when first/reconnect. */
	@Override
	public RoomDetailView attach(Long roomId, Actor actor, String connectionId) {
		Room room = roomRepository.findById(roomId)
				.orElseThrow(() -> new NotFoundException("Room not found"));
		if (!roomState.existsMember(roomId, actor)) {
			throw new ForbiddenException("Not a member of this room");
		}
		PresenceAttachResult attachResult = roomState.attachConnection(roomId, actor, connectionId);
		if (attachResult == PresenceAttachResult.ADDITIONAL_CONNECTION) {
			return roomState.detailView(roomId);
		}
		long revision = roomState.bumpRevision(roomId);
		RoomDetailView detail = roomState.detailView(roomId);
		MemberView member = roomState.memberView(roomId, actor).orElseThrow();
		// websoc6.1 — announce (→ Spring event → websoc7 STOMP)
		if (attachResult == PresenceAttachResult.RECONNECTED) {
			eventPublisher.publish(RoomRealtimeEvent.memberReconnected(room.getCode(), revision, member, detail));
		} else {
			eventPublisher.publish(RoomRealtimeEvent.roomUpdated(room.getCode(), revision, detail));
		}
		return detail;
	}

	/** websoc8 — Last socket gone → disconnected event + websoc8.1 grace timer. */
	@Override
	public void detach(Long roomId, Actor actor, String connectionId) {
		if (!roomState.existsMember(roomId, actor)) {
			return;
		}
		Room room = roomRepository.findById(roomId).orElse(null);
		if (room == null) {
			return;
		}
		boolean lastConnection = roomState.detachConnection(roomId, actor, connectionId);
		if (!lastConnection) {
			return;
		}
		long revision = roomState.bumpRevision(roomId);
		RoomDetailView detail = roomState.detailView(roomId);
		MemberView member = roomState.memberView(roomId, actor).orElseThrow();
		eventPublisher.publish(RoomRealtimeEvent.memberDisconnected(room.getCode(), revision, member, detail));

		// websoc8.1 — 30s then remove membership if still gone
		ScheduledFuture<?> task = scheduler.schedule(
				() -> memberRemovalService.remove(roomId, actor, MemberLeaveReason.GRACE_EXPIRED),
				GRACE_SECONDS,
				TimeUnit.SECONDS);
		roomState.setGraceTask(roomId, actor, task);
	}

	@Override
	public boolean isMember(Long roomId, Actor actor) {
		return roomState.existsMember(roomId, actor);
	}

	@PreDestroy
	void shutdown() {
		scheduler.shutdownNow();
	}
}
