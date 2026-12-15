package com.palashvishwas.games.spring_bluff.game.adapter.out.memory;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import com.palashvishwas.games.spring_bluff.cards.domain.service.DeckDomainService;
import com.palashvishwas.games.spring_bluff.game.domain.model.Game;
import com.palashvishwas.games.spring_bluff.game.domain.model.GameParticipant;
import com.palashvishwas.games.spring_bluff.game.domain.model.GameSettings;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.UserActor;

class InMemoryGameRepositoryTest {

	private final InMemoryGameRepository repository = new InMemoryGameRepository();
	private final DeckDomainService decks = new DeckDomainService();

	private Game newGame(long seed) {
		return Game.start(
				1L,
				"ABCDEF",
				GameSettings.of(13),
				List.of(
						new GameParticipant(UserActor.of(1L), "A"),
						new GameParticipant(UserActor.of(2L), "B")),
				decks,
				new Random(seed),
				Instant.parse("2026-01-01T00:00:00Z"));
	}

	@Test
	void saveIfNoActiveRejectsSecondInProgressGame() {
		assertThat(repository.saveIfNoActive(newGame(1))).isPresent();
		assertThat(repository.saveIfNoActive(newGame(2))).isEmpty();
		assertThat(repository.findByRoomCode("ABCDEF").orElseThrow().getPlayers())
				.hasSize(2);
	}

	@Test
	void saveIfNoActiveAllowsReplaceAfterAbort() {
		Game first = repository.saveIfNoActive(newGame(1)).orElseThrow();
		Game aborted = first.removePlayer(UserActor.of(1L), new Random(1));
		repository.save(aborted);

		assertThat(repository.saveIfNoActive(newGame(3))).isPresent();
	}
}
