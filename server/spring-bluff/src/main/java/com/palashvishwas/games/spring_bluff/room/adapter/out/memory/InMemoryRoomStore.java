package com.palashvishwas.games.spring_bluff.room.adapter.out.memory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.ConflictException;
import com.palashvishwas.games.spring_bluff.room.application.port.out.PresenceAttachResult;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomStatePort;
import com.palashvishwas.games.spring_bluff.room.application.result.MemberView;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomDetailView;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMember;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomStatus;

@Component
@ConditionalOnProperty(prefix = "bluff.room", name = "store", havingValue = "memory", matchIfMissing = true)
public class InMemoryRoomStore implements RoomStatePort {

	private final AtomicLong roomIdSeq = new AtomicLong(1);
	private final AtomicLong memberIdSeq = new AtomicLong(1);
	private final ConcurrentHashMap<Long, RoomEntry> byId = new ConcurrentHashMap<>();
	private final ConcurrentHashMap<String, Long> codeToId = new ConcurrentHashMap<>();

	public long nextRoomId() {
		return roomIdSeq.getAndIncrement();
	}

	public long nextMemberId() {
		return memberIdSeq.getAndIncrement();
	}

	public void putRoom(Room room) {
		byId.compute(room.getId(), (id, existing) -> {
			RoomEntry entry = existing != null ? existing : new RoomEntry();
			entry.room = room;
			return entry;
		});
		codeToId.put(room.getCode(), room.getId());
	}

	public void removeRoom(Long roomId) {
		RoomEntry removed = byId.remove(roomId);
		if (removed != null && removed.room != null) {
			codeToId.remove(removed.room.getCode(), roomId);
			removed.members.values().forEach(MemberEntry::cancelGrace);
		}
	}

	public Optional<Room> findRoomById(Long id) {
		RoomEntry entry = byId.get(id);
		if (entry == null || entry.room == null || entry.room.getStatus() == RoomStatus.DELETED) {
			return Optional.empty();
		}
		return Optional.of(entry.room);
	}

	public Optional<Room> findRoomByCode(String code) {
		Long id = codeToId.get(code);
		if (id == null) {
			return Optional.empty();
		}
		return findRoomById(id);
	}

	public boolean existsByCode(String code) {
		return findRoomByCode(code).isPresent();
	}

	public List<Room> findAllOpen() {
		return byId.values().stream()
				.map(e -> e.room)
				.filter(r -> r != null && r.getStatus() == RoomStatus.OPEN)
				.toList();
	}

	public List<Room> findOpenByMember(Actor actor) {
		String key = actorKey(actor);
		List<Room> rooms = new ArrayList<>();
		for (RoomEntry entry : byId.values()) {
			if (entry.room != null
					&& entry.room.getStatus() == RoomStatus.OPEN
					&& entry.members.containsKey(key)) {
				rooms.add(entry.room);
			}
		}
		return rooms;
	}

	public RoomMember saveMember(RoomMember member) {
		RoomEntry entry = requireEntry(member.getRoomId());
		String key = actorKey(member.getActor());
		MemberEntry memberEntry = entry.members.computeIfAbsent(key, ignored -> new MemberEntry());
		RoomMember stored = member.getId() == null
				? RoomMember.restore(
						nextMemberId(),
						member.getRoomId(),
						member.getActor(),
						member.getRole(),
						member.getDisplayName(),
						member.getAvatarImageId(),
						member.getJoinedAt())
				: member;
		memberEntry.member = stored;
		return stored;
	}

	/** Put-if-absent: fails when the actor already has a membership. */
	public RoomMember insertMember(RoomMember member) {
		RoomEntry entry = requireEntry(member.getRoomId());
		String key = actorKey(member.getActor());
		MemberEntry candidate = new MemberEntry();
		MemberEntry existing = entry.members.putIfAbsent(key, candidate);
		if (existing != null && existing.member != null) {
			throw new ConflictException("Already in this room");
		}
		MemberEntry slot = existing != null ? existing : candidate;
		synchronized (slot) {
			if (slot.member != null) {
				throw new ConflictException("Already in this room");
			}
			RoomMember stored = RoomMember.restore(
					member.getId() == null ? nextMemberId() : member.getId(),
					member.getRoomId(),
					member.getActor(),
					member.getRole(),
					member.getDisplayName(),
					member.getAvatarImageId(),
					member.getJoinedAt());
			slot.member = stored;
			return stored;
		}
	}

	public Optional<RoomMember> findMember(Long roomId, Actor actor) {
		RoomEntry entry = byId.get(roomId);
		if (entry == null) {
			return Optional.empty();
		}
		MemberEntry memberEntry = entry.members.get(actorKey(actor));
		return memberEntry == null ? Optional.empty() : Optional.ofNullable(memberEntry.member);
	}

	public boolean existsMember(Long roomId, Actor actor) {
		return findMember(roomId, actor).isPresent();
	}

	public void deleteMember(Long roomId, Actor actor) {
		RoomEntry entry = byId.get(roomId);
		if (entry == null) {
			return;
		}
		MemberEntry removed = entry.members.remove(actorKey(actor));
		if (removed != null) {
			removed.cancelGrace();
		}
	}

	public List<RoomMember> findMembers(Long roomId) {
		RoomEntry entry = byId.get(roomId);
		if (entry == null) {
			return List.of();
		}
		return entry.members.values().stream()
				.map(m -> m.member)
				.filter(m -> m != null)
				.sorted(Comparator.comparing(RoomMember::getJoinedAt))
				.toList();
	}

	public void deleteMembers(Long roomId) {
		RoomEntry entry = byId.get(roomId);
		if (entry == null) {
			return;
		}
		entry.members.values().forEach(MemberEntry::cancelGrace);
		entry.members.clear();
	}

	public long bumpRevision(Long roomId) {
		return requireEntry(roomId).revision.incrementAndGet();
	}

	public long revision(Long roomId) {
		RoomEntry entry = byId.get(roomId);
		return entry == null ? 0L : entry.revision.get();
	}

	public PresenceAttachResult attachConnection(Long roomId, Actor actor, String connectionId) {
		MemberEntry memberEntry = requireMemberEntry(roomId, actor);
		boolean restoreAfterDisconnect = memberEntry.disconnectAnnounced;
		boolean firstConnection = memberEntry.connectionIds.isEmpty();
		memberEntry.connectionIds.add(connectionId);
		memberEntry.cancelGrace();
		memberEntry.online = true;
		memberEntry.disconnectAnnounced = false;
		if (restoreAfterDisconnect) {
			return PresenceAttachResult.RECONNECTED;
		}
		if (firstConnection) {
			return PresenceAttachResult.FIRST_ONLINE;
		}
		return PresenceAttachResult.ADDITIONAL_CONNECTION;
	}

	public boolean detachConnection(Long roomId, Actor actor, String connectionId) {
		MemberEntry memberEntry = memberEntry(roomId, actor);
		if (memberEntry == null) {
			return false;
		}
		if (!memberEntry.connectionIds.remove(connectionId)) {
			return false;
		}
		if (!memberEntry.connectionIds.isEmpty()) {
			return false;
		}
		memberEntry.online = false;
		memberEntry.disconnectAnnounced = true;
		return true;
	}

	public void setOnline(Long roomId, Actor actor, boolean online) {
		MemberEntry memberEntry = memberEntry(roomId, actor);
		if (memberEntry != null) {
			memberEntry.online = online;
		}
	}

	public void setGraceTask(Long roomId, Actor actor, ScheduledFuture<?> task) {
		MemberEntry memberEntry = memberEntry(roomId, actor);
		if (memberEntry == null) {
			return;
		}
		memberEntry.cancelGrace();
		memberEntry.graceTask = task;
	}

	public void cancelGrace(Long roomId, Actor actor) {
		MemberEntry memberEntry = memberEntry(roomId, actor);
		if (memberEntry != null) {
			memberEntry.cancelGrace();
		}
	}

	public boolean isOnline(Long roomId, Actor actor) {
		MemberEntry memberEntry = memberEntry(roomId, actor);
		return memberEntry != null && memberEntry.online;
	}

	public Optional<RoomMember> findOldestMember(Long roomId) {
		return findMembers(roomId).stream().findFirst();
	}

	public RoomDetailView detailView(Long roomId) {
		RoomEntry entry = requireEntry(roomId);
		Room room = entry.room;
		List<MemberView> members = entry.members.values().stream()
				.filter(m -> m.member != null)
				.sorted(Comparator.comparing(m -> m.member.getJoinedAt()))
				.map(m -> toMemberView(m.member, m.online))
				.toList();
		return new RoomDetailView(
				room.getId(),
				room.getCode(),
				room.getAdmin(),
				room.isLocked(),
				room.getStatus(),
				entry.revision.get(),
				members);
	}

	public MemberView toMemberView(RoomMember member, boolean online) {
		return new MemberView(
				member.getActor(),
				member.getDisplayName(),
				member.getAvatarImageId(),
				member.getRole(),
				online,
				member.getJoinedAt());
	}

	public Optional<MemberView> memberView(Long roomId, Actor actor) {
		MemberEntry entry = memberEntry(roomId, actor);
		if (entry == null || entry.member == null) {
			return Optional.empty();
		}
		return Optional.of(toMemberView(entry.member, entry.online));
	}

	public static String actorKey(Actor actor) {
		return actor.type().name() + ":" + actor.id();
	}

	private RoomEntry requireEntry(Long roomId) {
		RoomEntry entry = byId.get(roomId);
		if (entry == null || entry.room == null) {
			throw new IllegalStateException("Room not found: " + roomId);
		}
		return entry;
	}

	private MemberEntry requireMemberEntry(Long roomId, Actor actor) {
		MemberEntry entry = memberEntry(roomId, actor);
		if (entry == null || entry.member == null) {
			throw new IllegalStateException("Member not found");
		}
		return entry;
	}

	private MemberEntry memberEntry(Long roomId, Actor actor) {
		RoomEntry entry = byId.get(roomId);
		if (entry == null) {
			return null;
		}
		return entry.members.get(actorKey(actor));
	}

	static final class RoomEntry {
		volatile Room room;
		final Map<String, MemberEntry> members = new ConcurrentHashMap<>();
		final AtomicLong revision = new AtomicLong(0);
	}

	static final class MemberEntry {
		volatile RoomMember member;
		volatile boolean online;
		volatile boolean disconnectAnnounced;
		final Set<String> connectionIds = ConcurrentHashMap.newKeySet();
		volatile ScheduledFuture<?> graceTask;

		void cancelGrace() {
			ScheduledFuture<?> task = graceTask;
			graceTask = null;
			if (task != null) {
				task.cancel(false);
			}
		}
	}
}
