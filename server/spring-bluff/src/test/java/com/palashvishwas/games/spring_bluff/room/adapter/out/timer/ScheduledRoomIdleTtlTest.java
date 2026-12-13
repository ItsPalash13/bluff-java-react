package com.palashvishwas.games.spring_bluff.room.adapter.out.timer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import java.time.Duration;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.palashvishwas.games.spring_bluff.room.application.port.in.ExpireIdleRoomUseCase;

@ExtendWith(MockitoExtension.class)
class ScheduledRoomIdleTtlTest {

	@Mock
	private ExpireIdleRoomUseCase expireIdleRoom;

	private ScheduledRoomIdleTtl ttl;

	@AfterEach
	void tearDown() {
		if (ttl != null) {
			ttl.shutdown();
		}
	}

	@Test
	void touchSchedulesExpireWithGeneration() {
		ttl = new ScheduledRoomIdleTtl(expireIdleRoom, Duration.ofMillis(50));
		ttl.touch("AbCdEf");

		assertThat(ttl.matchesGeneration("abcdef", 1L)).isTrue();
		verify(expireIdleRoom, timeout(500)).expire(eq("abcdef"), eq(1L));
	}

	@Test
	void retouchBumpsGenerationAndFiresOnlyLatest() throws Exception {
		ttl = new ScheduledRoomIdleTtl(expireIdleRoom, Duration.ofMillis(80));
		ttl.touch("room01");
		Thread.sleep(30);
		ttl.touch("ROOM01");

		assertThat(ttl.matchesGeneration("room01", 1L)).isFalse();
		assertThat(ttl.matchesGeneration("room01", 2L)).isTrue();
		verify(expireIdleRoom, timeout(500)).expire(eq("room01"), eq(2L));
		verifyNoMoreInteractions(expireIdleRoom);
	}

	@Test
	void cancelStopsExpiry() throws Exception {
		ttl = new ScheduledRoomIdleTtl(expireIdleRoom, Duration.ofMillis(40));
		ttl.touch("STOPME");
		ttl.cancel("stopme");
		Thread.sleep(100);
		verifyNoInteractions(expireIdleRoom);
	}
}
