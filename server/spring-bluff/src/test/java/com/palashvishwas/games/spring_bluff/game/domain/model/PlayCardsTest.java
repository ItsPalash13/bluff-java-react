package com.palashvishwas.games.spring_bluff.game.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import com.palashvishwas.games.spring_bluff.cards.domain.model.Card;
import com.palashvishwas.games.spring_bluff.cards.domain.model.Rank;
import com.palashvishwas.games.spring_bluff.cards.domain.service.DeckDomainService;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.UserActor;
import com.palashvishwas.games.spring_bluff.platform.exception.ConflictException;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

class PlayCardsTest {

	private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
	private final DeckDomainService deckService = new DeckDomainService();

	private Game start(long seed) {
		return Game.start(
				1L,
				"ABCDEF",
				GameSettings.of(13),
				List.of(
						new GameParticipant(UserActor.of(1L), "A"),
						new GameParticipant(UserActor.of(2L), "B"),
						new GameParticipant(UserActor.of(3L), "C")),
				deckService,
				new Random(seed),
				NOW);
	}

	@Test
	void leadOpensRoundThenTurnAdvances() {
		Game game = start(42);
		Actor lead = game.getCurrentRound().lead();
		Card card = game.findPlayer(lead).orElseThrow().hand().cards().get(0);

		Game after = game.play(lead, List.of(card), Rank.ACE, NOW);

		assertThat(after.getCurrentRound().isInProgress()).isTrue();
		assertThat(after.getCurrentRound().declaredRank()).isEqualTo(Rank.ACE);
		assertThat(after.getCurrentRound().pile().cardCount()).isEqualTo(1);
		assertThat(after.getCurrentRound().currentPlayer()).isNotEqualTo(lead);
		assertThat(after.findPlayer(lead).orElseThrow().hand().count()).isEqualTo(12);
		assertThat(after.getRevision()).isGreaterThan(game.getRevision());
	}

	@Test
	void nonLeadCannotOpenNewRound() {
		Game game = start(42);
		Actor lead = game.getCurrentRound().lead();
		Actor other = game.getPlayers().stream()
				.map(Player::actor)
				.filter(a -> !a.equals(lead))
				.findFirst()
				.orElseThrow();
		// Force current to other illegally shouldn't happen; domain checks currentPlayer
		assertThatThrownBy(() -> game.play(other, List.of(game.findPlayer(other).orElseThrow().hand().cards().get(0)), Rank.ACE, NOW))
				.isInstanceOf(ConflictException.class);
	}

	@Test
	void secondPlayerPlaysWithoutDeclaredRank() {
		Game game = start(7);
		Actor lead = game.getCurrentRound().lead();
		Card first = game.findPlayer(lead).orElseThrow().hand().cards().get(0);
		Game opened = game.play(lead, List.of(first), Rank.KING, NOW);
		Actor current = opened.getCurrentRound().currentPlayer();
		Card second = opened.findPlayer(current).orElseThrow().hand().cards().get(0);

		Game after = opened.play(current, List.of(second), null, NOW);

		assertThat(after.getCurrentRound().declaredRank()).isEqualTo(Rank.KING);
		assertThat(after.getCurrentRound().pile().cardCount()).isEqualTo(2);
	}

	@Test
	void leadLeaveInNewRoundPicksRandomWhenNoHistory() {
		Game game = start(3);
		Actor lead = game.getCurrentRound().lead();

		Game after = game.removePlayer(lead, new Random(1));

		assertThat(after.hasPlayer(lead)).isFalse();
		assertThat(after.getCurrentRound().isNewRound()).isTrue();
		assertThat(after.hasPlayer(after.getCurrentRound().lead())).isTrue();
	}

	@Test
	void currentPlayerLeaveAdvancesTurn() {
		Game game = start(9);
		Actor lead = game.getCurrentRound().lead();
		Card card = game.findPlayer(lead).orElseThrow().hand().cards().get(0);
		Game opened = game.play(lead, List.of(card), Rank.QUEEN, NOW);
		Actor current = opened.getCurrentRound().currentPlayer();

		Game after = opened.removePlayer(current, new Random(1));

		assertThat(after.hasPlayer(current)).isFalse();
		assertThat(after.getCurrentRound().isInProgress()).isTrue();
		assertThat(after.hasPlayer(after.getCurrentRound().currentPlayer())).isTrue();
		assertThat(after.getCurrentRound().currentPlayer()).isNotEqualTo(current);
	}

	@Test
	void playRejectsTooManyCards() {
		Game game = start(1);
		Actor lead = game.getCurrentRound().lead();
		List<Card> five = game.findPlayer(lead).orElseThrow().hand().cards().subList(0, 5);
		assertThatThrownBy(() -> game.play(lead, five, Rank.ACE, NOW)).isInstanceOf(ValidationException.class);
	}
}
