package com.palashvishwas.games.spring_bluff.room.adapter.out.redis;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ScheduledFuture;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.ActorType;
import com.palashvishwas.games.spring_bluff.platform.exception.ConflictException;
import com.palashvishwas.games.spring_bluff.room.adapter.out.support.LocalPresenceIndex;
import com.palashvishwas.games.spring_bluff.room.application.port.out.PresenceAttachResult;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomStatePort;
import com.palashvishwas.games.spring_bluff.room.application.result.MemberView;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomDetailView;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMember;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMemberRole;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomStatus;

/**
 * Redis-backed rooms/members; presence/grace remain JVM-local via {@link LocalPresenceIndex}.
 */
@Component
@ConditionalOnProperty(prefix = "bluff.room", name = "store", havingValue = "redis")
public class RedisRoomStore implements RoomStatePort {

	private static final String ROOM_ID_SEQ = "bluff:room:idseq";
	private static final String MEMBER_ID_SEQ = "bluff:room:member:idseq";
	private static final String ROOM_INDEX = "bluff:room:ids";
	private static final String CODE_PREFIX = "bluff:room:code:";
	private static final String ROOM_PREFIX = "bluff:room:";
	private static final String MEMBERS_PREFIX = "bluff:room:members:";

	private final StringRedisTemplate redis;
	private final JsonMapper jsonMapper;
	private final LocalPresenceIndex presence;

	public RedisRoomStore(StringRedisTemplate redis, JsonMapper jsonMapper, LocalPresenceIndex presence) {
		this.redis = redis;
		this.jsonMapper = jsonMapper;
		this.presence = presence;
	}

	public Room saveRoom(Room room) {
		Room toStore = room;
		if (toStore.getId() == null) {
			Long id = redis.opsForValue().increment(ROOM_ID_SEQ);
			toStore = Room.restore(
					id,
					toStore.getCode(),
					toStore.getName(),
					toStore.getAdmin(),
					toStore.isLocked(),
					toStore.getStatus(),
					toStore.getCreatedAt(),
					toStore.getUpdatedAt());
		}
		writeJson(ROOM_PREFIX + toStore.getId(), RoomDocument.from(toStore));
		redis.opsForValue().set(CODE_PREFIX + toStore.getCode(), String.valueOf(toStore.getId()));
		redis.opsForSet().add(ROOM_INDEX, String.valueOf(toStore.getId()));
		return toStore;
	}

	public void removeRoom(Long roomId) {
		findRoomById(roomId).ifPresent(room -> redis.delete(CODE_PREFIX + room.getCode()));
		redis.delete(ROOM_PREFIX + roomId);
		redis.delete(MEMBERS_PREFIX + roomId);
		redis.opsForSet().remove(ROOM_INDEX, String.valueOf(roomId));
		presence.clearRoom(roomId);
	}

	public Optional<Room> findRoomById(Long id) {
		RoomDocument doc = readJson(ROOM_PREFIX + id, RoomDocument.class);
		if (doc == null || doc.status() == RoomStatus.DELETED) {
			return Optional.empty();
		}
		return Optional.of(doc.toDomain());
	}

	public Optional<Room> findRoomByCode(String code) {
		String id = redis.opsForValue().get(CODE_PREFIX + code);
		if (id == null) {
			return Optional.empty();
		}
		return findRoomById(Long.valueOf(id));
	}

	public boolean existsByCode(String code) {
		return findRoomByCode(code).isPresent();
	}

	public List<Room> findAllOpen() {
		Set<String> ids = redis.opsForSet().members(ROOM_INDEX);
		if (ids == null || ids.isEmpty()) {
			return List.of();
		}
		List<Room> rooms = new ArrayList<>();
		for (String id : ids) {
			findRoomById(Long.valueOf(id)).filter(room -> room.getStatus() == RoomStatus.OPEN).ifPresent(rooms::add);
		}
		return rooms;
	}

	public List<Room> findOpenByMember(Actor actor) {
		String key = actorKey(actor);
		List<Room> rooms = new ArrayList<>();
		for (Room room : findAllOpen()) {
			if (Boolean.TRUE.equals(redis.opsForHash().hasKey(MEMBERS_PREFIX + room.getId(), key))) {
				rooms.add(room);
			}
		}
		return rooms;
	}

	public RoomMember saveMember(RoomMember member) {
		RoomMember stored = member;
		if (stored.getId() == null) {
			Long id = redis.opsForValue().increment(MEMBER_ID_SEQ);
			stored = RoomMember.restore(
					id,
					member.getRoomId(),
					member.getActor(),
					member.getRole(),
					member.getDisplayName(),
					member.getAvatarImageId(),
					member.getJoinedAt());
		}
		writeHashJson(MEMBERS_PREFIX + stored.getRoomId(), actorKey(stored.getActor()), MemberDocument.from(stored));
		return stored;
	}

	/** Hash put-if-absent so a racing double-join cannot overwrite. */
	public RoomMember insertMember(RoomMember member) {
		Long id = redis.opsForValue().increment(MEMBER_ID_SEQ);
		RoomMember stored = RoomMember.restore(
				id,
				member.getRoomId(),
				member.getActor(),
				member.getRole(),
				member.getDisplayName(),
				member.getAvatarImageId(),
				member.getJoinedAt());
		try {
			Boolean created = redis.opsForHash().putIfAbsent(
					MEMBERS_PREFIX + stored.getRoomId(),
					actorKey(stored.getActor()),
					jsonMapper.writeValueAsString(MemberDocument.from(stored)));
			if (!Boolean.TRUE.equals(created)) {
				throw new ConflictException("Already in this room");
			}
			return stored;
		} catch (JacksonException ex) {
			throw new IllegalStateException("Failed to serialize redis payload", ex);
		}
	}

	public Optional<RoomMember> findMember(Long roomId, Actor actor) {
		MemberDocument doc = readHashJson(MEMBERS_PREFIX + roomId, actorKey(actor), MemberDocument.class);
		return doc == null ? Optional.empty() : Optional.of(doc.toDomain());
	}

	public boolean memberExists(Long roomId, Actor actor) {
		return Boolean.TRUE.equals(redis.opsForHash().hasKey(MEMBERS_PREFIX + roomId, actorKey(actor)));
	}

	public void deleteMember(Long roomId, Actor actor) {
		redis.opsForHash().delete(MEMBERS_PREFIX + roomId, actorKey(actor));
		presence.clearMember(roomId, actor);
	}

	public List<RoomMember> findMembers(Long roomId) {
		Map<Object, Object> entries = redis.opsForHash().entries(MEMBERS_PREFIX + roomId);
		if (entries == null || entries.isEmpty()) {
			return List.of();
		}
		List<RoomMember> members = new ArrayList<>();
		for (Object value : entries.values()) {
			try {
				members.add(jsonMapper.readValue(String.valueOf(value), MemberDocument.class).toDomain());
			} catch (JacksonException ex) {
				throw new IllegalStateException("Corrupt redis member payload", ex);
			}
		}
		members.sort(Comparator.comparing(RoomMember::getJoinedAt));
		return members;
	}

	public void deleteMembers(Long roomId) {
		redis.delete(MEMBERS_PREFIX + roomId);
		presence.clearRoom(roomId);
	}

	@Override
	public long bumpRevision(Long roomId) {
		return presence.bumpRevision(roomId);
	}

	@Override
	public RoomDetailView detailView(Long roomId) {
		Room room = findRoomById(roomId).orElseThrow(() -> new IllegalStateException("Room not found: " + roomId));
		List<MemberView> members = findMembers(roomId).stream()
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
		return findMember(roomId, actor).map(member -> toMemberView(member, presence.isOnline(roomId, actor)));
	}

	@Override
	public boolean existsMember(Long roomId, Actor actor) {
		return memberExists(roomId, actor);
	}

	@Override
	public PresenceAttachResult attachConnection(Long roomId, Actor actor, String connectionId) {
		if (!memberExists(roomId, actor)) {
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
		return findMembers(roomId).stream().findFirst();
	}

	private static String actorKey(Actor actor) {
		return actor.type().name() + ":" + actor.id();
	}

	private void writeJson(String key, Object value) {
		try {
			redis.opsForValue().set(key, jsonMapper.writeValueAsString(value));
		} catch (JacksonException ex) {
			throw new IllegalStateException("Failed to serialize redis payload", ex);
		}
	}

	private void writeHashJson(String key, String field, Object value) {
		try {
			redis.opsForHash().put(key, field, jsonMapper.writeValueAsString(value));
		} catch (JacksonException ex) {
			throw new IllegalStateException("Failed to serialize redis payload", ex);
		}
	}

	private <T> T readJson(String key, Class<T> type) {
		String json = redis.opsForValue().get(key);
		if (json == null) {
			return null;
		}
		try {
			return jsonMapper.readValue(json, type);
		} catch (JacksonException ex) {
			throw new IllegalStateException("Corrupt redis payload for key " + key, ex);
		}
	}

	private <T> T readHashJson(String key, String field, Class<T> type) {
		Object json = redis.opsForHash().get(key, field);
		if (json == null) {
			return null;
		}
		try {
			return jsonMapper.readValue(String.valueOf(json), type);
		} catch (JacksonException ex) {
			throw new IllegalStateException("Corrupt redis hash payload for " + key + "/" + field, ex);
		}
	}

	record RoomDocument(
			Long id,
			String code,
			String name,
			ActorType adminActorType,
			String adminActorId,
			boolean locked,
			RoomStatus status,
			Instant createdAt,
			Instant updatedAt) {

		static RoomDocument from(Room room) {
			Actor admin = room.getAdmin();
			return new RoomDocument(
					room.getId(),
					room.getCode(),
					room.getName(),
					admin.type(),
					admin.id(),
					room.isLocked(),
					room.getStatus(),
					room.getCreatedAt(),
					room.getUpdatedAt());
		}

		Room toDomain() {
			return Room.restore(
					id,
					code,
					name,
					Actor.of(adminActorType, adminActorId),
					locked,
					status,
					createdAt,
					updatedAt);
		}
	}

	record MemberDocument(
			Long id,
			Long roomId,
			ActorType actorType,
			String actorId,
			RoomMemberRole role,
			String displayName,
			String avatarImageId,
			Instant joinedAt) {

		static MemberDocument from(RoomMember member) {
			Actor actor = member.getActor();
			return new MemberDocument(
					member.getId(),
					member.getRoomId(),
					actor.type(),
					actor.id(),
					member.getRole(),
					member.getDisplayName(),
					member.getAvatarImageId(),
					member.getJoinedAt());
		}

		RoomMember toDomain() {
			return RoomMember.restore(
					id,
					roomId,
					Actor.of(actorType, actorId),
					role,
					displayName,
					avatarImageId,
					joinedAt);
		}
	}
}
