package com.palashvishwas.games.spring_bluff.room.adapter.out.persistence;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ScheduledFuture;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.room.adapter.out.support.LocalPresenceIndex;
import com.palashvishwas.games.spring_bluff.room.application.port.out.PresenceAttachResult;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomMemberRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomStatePort;
import com.palashvishwas.games.spring_bluff.room.application.result.MemberView;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomDetailView;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMember;

/**
 * JPA-backed room/membership with JVM-local presence/revision overlay.
 */
@Component
@ConditionalOnProperty(prefix = "bluff.room", name = "store", havingValue = "persistence")
public class PersistentRoomStateAdapter implements RoomStatePort {

	private final RoomRepository roomRepository;
	private final RoomMemberRepository roomMemberRepository;
	private final LocalPresenceIndex presence;

	public PersistentRoomStateAdapter(
			RoomRepository roomRepository,
			RoomMemberRepository roomMemberRepository,
			LocalPresenceIndex presence) {
		this.roomRepository = roomRepository;
		this.roomMemberRepository = roomMemberRepository;
		this.presence = presence;
	}

	@Override
	public long bumpRevision(Long roomId) {
		return presence.bumpRevision(roomId);
	}

	@Override
	public RoomDetailView detailView(Long roomId) {
		Room room = roomRepository.findById(roomId)
				.orElseThrow(() -> new IllegalStateException("Room not found: " + roomId));
		List<MemberView> members = roomMemberRepository.findByRoomId(roomId).stream()
				.sorted(Comparator.comparing(RoomMember::getJoinedAt))
				.map(member -> toMemberView(member, presence.isOnline(roomId, member.getActor())))
				.toList();
		return new RoomDetailView(
				room.getId(),
				room.getCode(),
				room.getAdmin(),
				room.isLocked(),
				room.getStatus(),
				presence.revision(roomId),
				members);
	}

	@Override
	public MemberView toMemberView(RoomMember member, boolean online) {
		return new MemberView(
				member.getActor(),
				member.getDisplayName(),
				member.getAvatarImageId(),
				member.getRole(),
				online,
				member.getJoinedAt());
	}

	@Override
	public Optional<MemberView> memberView(Long roomId, Actor actor) {
		return roomMemberRepository.findByRoomIdAndActor(roomId, actor)
				.map(member -> toMemberView(member, presence.isOnline(roomId, actor)));
	}

	@Override
	public boolean existsMember(Long roomId, Actor actor) {
		return roomMemberRepository.existsByRoomIdAndActor(roomId, actor);
	}

	@Override
	public PresenceAttachResult attachConnection(Long roomId, Actor actor, String connectionId) {
		if (!existsMember(roomId, actor)) {
			throw new IllegalStateException("Member not found");
		}
		return presence.attachConnection(roomId, actor, connectionId);
	}

	@Override
	public boolean detachConnection(Long roomId, Actor actor, String connectionId) {
		return presence.detachConnection(roomId, actor, connectionId);
	}

	@Override
	public void setGraceTask(Long roomId, Actor actor, ScheduledFuture<?> task) {
		presence.setGraceTask(roomId, actor, task);
	}

	@Override
	public void cancelGrace(Long roomId, Actor actor) {
		presence.cancelGrace(roomId, actor);
	}

	@Override
	public boolean isOnline(Long roomId, Actor actor) {
		return presence.isOnline(roomId, actor);
	}

	@Override
	public Optional<RoomMember> findOldestMember(Long roomId) {
		return roomMemberRepository.findByRoomId(roomId).stream()
				.sorted(Comparator.comparing(RoomMember::getJoinedAt))
				.findFirst();
	}
}
