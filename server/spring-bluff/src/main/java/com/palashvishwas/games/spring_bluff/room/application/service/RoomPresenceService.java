package com.palashvishwas.games.spring_bluff.room.application.service;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import com.palashvishwas.games.spring_bluff.room.application.support.RoomLockRegistry;
import com.palashvishwas.games.spring_bluff.room.domain.model.MemberLeaveReason;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;

import jakarta.annotation.PreDestroy;

/** websoc6 / websoc8 / websoc8.1 — Presence + grace (implements RoomPresencePort). */
@Service
public class RoomPresenceService implements RoomPresencePort {

	private static final Logger log = LoggerFactory.getLogger(RoomPresenceService.class);

	public static final long GRACE_SECONDS = 30L;

	private final RoomStatePort roomState;
	private final RoomRepository roomRepository;
	private final MemberRemovalService memberRemovalService;
	private final RoomEventPublisher eventPublisher;
	private final RoomLockRegistry roomLocks;
	private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
		Thread t = new Thread(r, "room-presence-grace");
		t.setDaemon(true);
		return t;
	});

	public RoomPresenceService(
			RoomStatePort roomState,
			RoomRepository roomRepository,
			MemberRemovalService memberRemovalService,
			RoomEventPublisher eventPublisher,
			RoomLockRegistry roomLocks) {
		this.roomState = roomState;
		this.roomRepository = roomRepository;
		this.memberRemovalService = memberRemovalService;
		this.eventPublisher = eventPublisher;
		this.roomLocks = roomLocks;
	}

	/** websoc6 — Online for this connectionId; publish via websoc6.1 when first/reconnect. */
	@Override
	public RoomDetailView attach(Long roomId, Actor actor, String connectionId) {
		AttachOutcome outcome = roomLocks.execute(roomId, () -> {
			Room room = roomRepository.findById(roomId)
					.orElseThrow(() -> new NotFoundException("Room not found"));
			if (!roomState.existsMember(roomId, actor)) {
				throw new ForbiddenException("Not a member of this room");
			}
			PresenceAttachResult attachResult = roomState.attachConnection(roomId, actor, connectionId);
			if (attachResult == PresenceAttachResult.ADDITIONAL_CONNECTION) {
				return new AttachOutcome(roomState.detailView(roomId), null);
			}
			long revision = roomState.bumpRevision(roomId);
			RoomDetailView detail = roomState.detailView(roomId);
			MemberView member = roomState.memberView(roomId, actor).orElseThrow();
			RoomRealtimeEvent event = attachResult == PresenceAttachResult.RECONNECTED
					? RoomRealtimeEvent.memberReconnected(room.getCode(), revision, member, detail)
					: RoomRealtimeEvent.roomUpdated(room.getCode(), revision, detail);
			return new AttachOutcome(detail, event);
		});
		if (outcome.event() != null) {
			eventPublisher.publish(outcome.event());
		}
		return outcome.detail();
	}

	/** websoc8 — Last socket gone → disconnected event + websoc8.1 grace timer. */
	@Override
	public void detach(Long roomId, Actor actor, String connectionId) {
		RoomRealtimeEvent disconnected = roomLocks.execute(roomId, () -> {
			if (!roomState.existsMember(roomId, actor)) {
				return null;
			}
			Room room = roomRepository.findById(roomId).orElse(null);
			if (room == null) {
				return null;
			}
			boolean lastConnection = roomState.detachConnection(roomId, actor, connectionId);
			if (!lastConnection) {
				return null;
			}
			long revision = roomState.bumpRevision(roomId);
			RoomDetailView detail = roomState.detailView(roomId);
			MemberView member = roomState.memberView(roomId, actor).orElseThrow();
			RoomRealtimeEvent event = RoomRealtimeEvent.memberDisconnected(
					room.getCode(), revision, member, detail);

			// websoc8.1 — 30s then remove membership if still gone (re-check under room lock in remove)
			ScheduledFuture<?> task = scheduler.schedule(
					() -> runGraceExpiry(roomId, actor),
					GRACE_SECONDS,
					TimeUnit.SECONDS);
			roomState.setGraceTask(roomId, actor, task);
			return event;
		});
		if (disconnected != null) {
			eventPublisher.publish(disconnected);
		}
	}

	private void runGraceExpiry(Long roomId, Actor actor) {
		try {
			memberRemovalService.remove(roomId, actor, MemberLeaveReason.GRACE_EXPIRED);
		} catch (RuntimeException ex) {
			log.error("Grace expiry removal failed for roomId={} actor={}", roomId, actor.rateLimitKey(), ex);
		}
	}

	@Override
	public boolean isMember(Long roomId, Actor actor) {
		return roomState.existsMember(roomId, actor);
	}

	@PreDestroy
	void shutdown() {
		scheduler.shutdownNow();
	}

	private record AttachOutcome(RoomDetailView detail, RoomRealtimeEvent event) {
	}
}
