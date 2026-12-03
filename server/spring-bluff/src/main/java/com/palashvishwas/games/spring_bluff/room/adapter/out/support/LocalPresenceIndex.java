package com.palashvishwas.games.spring_bluff.room.adapter.out.support;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.atomic.AtomicLong;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.room.application.port.out.PresenceAttachResult;

/**
 * JVM-local connection / online / grace / revision overlay used by persistence (and usable by redis grace).
 */
public class LocalPresenceIndex {

	private final ConcurrentHashMap<Long, AtomicLong> revisions = new ConcurrentHashMap<>();
	private final ConcurrentHashMap<String, Presence> byMember = new ConcurrentHashMap<>();

	public long bumpRevision(Long roomId) {
		return revisions.computeIfAbsent(roomId, id -> new AtomicLong(0)).incrementAndGet();
	}

	public long revision(Long roomId) {
		AtomicLong value = revisions.get(roomId);
		return value == null ? 0L : value.get();
	}

	public void clearRoom(Long roomId) {
		revisions.remove(roomId);
		String prefix = roomId + "|";
		byMember.keySet().removeIf(key -> key.startsWith(prefix));
	}

	public void clearMember(Long roomId, Actor actor) {
		Presence removed = byMember.remove(memberKey(roomId, actor));
		if (removed != null) {
			removed.cancelGrace();
		}
	}

	public PresenceAttachResult attachConnection(Long roomId, Actor actor, String connectionId) {
		Presence presence = byMember.computeIfAbsent(memberKey(roomId, actor), ignored -> new Presence());
		boolean restoreAfterDisconnect = presence.disconnectAnnounced;
		boolean firstConnection = presence.connectionIds.isEmpty();
		presence.connectionIds.add(connectionId);
		presence.cancelGrace();
		presence.online = true;
		presence.disconnectAnnounced = false;
		if (restoreAfterDisconnect) {
			return PresenceAttachResult.RECONNECTED;
		}
		if (firstConnection) {
			return PresenceAttachResult.FIRST_ONLINE;
		}
		return PresenceAttachResult.ADDITIONAL_CONNECTION;
	}

	public boolean detachConnection(Long roomId, Actor actor, String connectionId) {
		Presence presence = byMember.get(memberKey(roomId, actor));
		if (presence == null) {
			return false;
		}
		if (!presence.connectionIds.remove(connectionId)) {
			return false;
		}
		if (!presence.connectionIds.isEmpty()) {
			return false;
		}
		presence.online = false;
		presence.disconnectAnnounced = true;
		return true;
	}

	public void setGraceTask(Long roomId, Actor actor, ScheduledFuture<?> task) {
		Presence presence = byMember.get(memberKey(roomId, actor));
		if (presence == null) {
			return;
		}
		presence.cancelGrace();
		presence.graceTask = task;
	}

	public void cancelGrace(Long roomId, Actor actor) {
		Presence presence = byMember.get(memberKey(roomId, actor));
		if (presence != null) {
			presence.cancelGrace();
		}
	}

	public boolean isOnline(Long roomId, Actor actor) {
		Presence presence = byMember.get(memberKey(roomId, actor));
		return presence != null && presence.online;
	}

	private static String memberKey(Long roomId, Actor actor) {
		return roomId + "|" + actor.type().name() + ":" + actor.id();
	}

	static final class Presence {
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
