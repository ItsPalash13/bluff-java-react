package com.palashvishwas.games.spring_bluff.room.application.port.out;

import java.util.Optional;
import java.util.concurrent.ScheduledFuture;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.room.application.result.MemberView;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomDetailView;
import com.palashvishwas.games.spring_bluff.room.domain.model.RoomMember;

public interface RoomStatePort {

	long bumpRevision(Long roomId);

	RoomDetailView detailView(Long roomId);

	MemberView toMemberView(RoomMember member, boolean online);

	Optional<MemberView> memberView(Long roomId, Actor actor);

	boolean existsMember(Long roomId, Actor actor);

	PresenceAttachResult attachConnection(Long roomId, Actor actor, String connectionId);

	/** @return true when this was the last connection and grace should start */
	boolean detachConnection(Long roomId, Actor actor, String connectionId);

	void setGraceTask(Long roomId, Actor actor, ScheduledFuture<?> task);

	void cancelGrace(Long roomId, Actor actor);

	boolean isOnline(Long roomId, Actor actor);

	Optional<RoomMember> findOldestMember(Long roomId);
}
