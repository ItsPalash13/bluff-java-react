package com.palashvishwas.games.spring_bluff.room.adapter.out.support;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.UserActor;
import com.palashvishwas.games.spring_bluff.room.application.port.out.PresenceAttachResult;

/**
 * Race: Socket A drops; Socket B reconnects; A's late disconnect must not
 * mark the player offline while B is still connected.
 */
class LocalPresenceIndexTest {

	private static final Long ROOM_ID = 10L;
	private static final String SOCKET_A = "connection-101";
	private static final String SOCKET_B = "connection-102";

	private final UserActor actor = UserActor.of(1L);
	private LocalPresenceIndex presence;

	@BeforeEach
	void setUp() {
		presence = new LocalPresenceIndex();
	}

	@Test
	void lateDetachOfOldSocketDoesNotMarkOfflineWhenNewerSocketStillConnected() {
		presence.attachConnection(ROOM_ID, actor, SOCKET_A);
		presence.attachConnection(ROOM_ID, actor, SOCKET_B);

		boolean lastGone = presence.detachConnection(ROOM_ID, actor, SOCKET_A);

		assertThat(lastGone).isFalse();
		assertThat(presence.isOnline(ROOM_ID, actor)).isTrue();
	}

	@Test
	void lateDetachOfAlreadyReplacedSocketIsNoOpAfterReconnect() {
		presence.attachConnection(ROOM_ID, actor, SOCKET_A);
		assertThat(presence.detachConnection(ROOM_ID, actor, SOCKET_A)).isTrue();
		assertThat(presence.isOnline(ROOM_ID, actor)).isFalse();

		assertThat(presence.attachConnection(ROOM_ID, actor, SOCKET_B))
				.isEqualTo(PresenceAttachResult.RECONNECTED);
		assertThat(presence.isOnline(ROOM_ID, actor)).isTrue();

		boolean lateA = presence.detachConnection(ROOM_ID, actor, SOCKET_A);

		assertThat(lateA).isFalse();
		assertThat(presence.isOnline(ROOM_ID, actor)).isTrue();
	}
}
