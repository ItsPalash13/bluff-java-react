package com.palashvishwas.games.spring_bluff.game.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import com.palashvishwas.games.spring_bluff.cards.domain.service.DeckDomainService;
import com.palashvishwas.games.spring_bluff.game.domain.model.states.game.GameStates;
import com.palashvishwas.games.spring_bluff.game.domain.model.states.round.RoundStates;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.UserActor;

class GameAndRoundStateTest {

	private final DeckDomainService deckService = new DeckDomainService();

	@Test
	void gameStartsInProgressAndCanFinishOrAbort() {
		Game game = Game.start(
				1L,
				"ABCDEF",
				GameSettings.of(13),
				List.of(
						new GameParticipant(UserActor.of(1L), "A"),
						new GameParticipant(UserActor.of(2L), "B")),
				deckService,
				new Random(1),
				Instant.parse("2026-01-01T00:00:00Z"));

		assertThat(game.getStatus()).isEqualTo(GameStatus.IN_PROGRESS);
		assertThat(game.isInProgress()).isTrue();
		assertThat(game.finish().getStatus()).isEqualTo(GameStatus.FINISHED);
		assertThat(game.abort().getStatus()).isEqualTo(GameStatus.ABORTED);
		assertThat(GameStates.of(GameStatus.FINISHED).isInProgress()).isFalse();
	}

	@Test
	void terminalGameIgnoresPresenceAndRemoval() {
		Game aborted = Game.start(
				1L,
				"ABCDEF",
				GameSettings.of(13),
				List.of(
						new GameParticipant(UserActor.of(1L), "A"),
						new GameParticipant(UserActor.of(2L), "B")),
				deckService,
				new Random(2),
				Instant.parse("2026-01-01T00:00:00Z")).abort();

		assertThat(aborted.markDisconnected(UserActor.of(1L))).isSameAs(aborted);
		assertThat(aborted.removePlayer(UserActor.of(1L), new Random(3))).isSameAs(aborted);
		assertThat(aborted.finish()).isSameAs(aborted);
	}

	@Test
	void roundStartsAsNewRoundAndCanChangeLead() {
		var lead = UserActor.of(1L);
		var other = UserActor.of(2L);
		Round round = Round.newRound(lead);

		assertThat(round.status()).isEqualTo(RoundStatus.NEW_ROUND);
		assertThat(round.isNewRound()).isTrue();
		assertThat(round.withLead(other).lead()).isEqualTo(other);
		assertThat(RoundStates.of(RoundStatus.NEW_ROUND).isNewRound()).isTrue();
	}
}
