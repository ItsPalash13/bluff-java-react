package com.palashvishwas.games.spring_bluff.game.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import com.palashvishwas.games.spring_bluff.cards.domain.model.Card;
import com.palashvishwas.games.spring_bluff.cards.domain.model.Rank;
import com.palashvishwas.games.spring_bluff.cards.domain.model.Suit;
import com.palashvishwas.games.spring_bluff.cards.domain.service.DeckDomainService;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.UserActor;

class HandleTimeoutTest {

	private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
	private final DeckDomainService deckService = new DeckDomainService();

	private Game start(long seed) {
		return Game.start(
				1L,
				"ABCDEF",
				GameSettings.of(13, Duration.ofSeconds(10)),
				List.of(
						new GameParticipant(UserActor.of(1L), "A"),
						new GameParticipant(UserActor.of(2L), "B"),
						new GameParticipant(UserActor.of(3L), "C")),
				deckService,
				new Random(seed),
				NOW);
	}

	@Test
	void startSetsLeadOpenDeadline() {
		Game game = start(1);
		assertThat(game.getCurrentRound().actionDeadlineAt()).isEqualTo(NOW.plusSeconds(10));
	}

	@Test
	void prematureTimeoutIsNoOp() {
		Game game = start(1);
		Game after = game.handleTimeout(NOW.plusSeconds(5), new Random(1));
		assertThat(after).isSameAs(game);
	}

	@Test
	void newRoundTimeoutSkipsLeadAndResetsDeadline() {
		Game game = start(42);
		Actor lead = game.getCurrentRound().lead();
		Instant fired = game.getCurrentRound().actionDeadlineAt();

		Game after = game.handleTimeout(fired, new Random(1));

		assertThat(after.getCurrentRound().isNewRound()).isTrue();
		assertThat(after.getCurrentRound().lead()).isNotEqualTo(lead);
		assertThat(after.hasPlayer(after.getCurrentRound().lead())).isTrue();
		assertThat(after.getCurrentRound().actionDeadlineAt()).isEqualTo(fired.plusSeconds(10));
		assertThat(after.getRevision()).isGreaterThan(game.getRevision());
	}

	@Test
	void newRoundTimeoutPrefersLastResolvedPileThenSeatOrder() {
		Game game = start(7);
		Actor lead = game.getCurrentRound().lead();
		Actor preferred = game.getPlayers().stream()
				.map(Player::actor)
				.filter(a -> !a.equals(lead))
				.findFirst()
				.orElseThrow();
		Play historyPlay = new Play(preferred, List.of(Card.of(Rank.ACE, Suit.SPADES)), NOW);
		Game withHistory = game.withLastResolvedPlays(PlayStack.of(List.of(historyPlay)));

		Game after = withHistory.handleTimeout(withHistory.getCurrentRound().actionDeadlineAt(), new Random(99));

		assertThat(after.getCurrentRound().lead()).isEqualTo(preferred);
	}

	@Test
	void newRoundTimeoutSkipsDisconnectedWhenActiveExists() {
		Game game = start(3);
		Actor lead = game.getCurrentRound().lead();
		List<Player> others = game.getPlayers().stream()
				.filter(p -> !p.actor().equals(lead))
				.toList();
		Actor firstOther = others.get(0).actor();
		Actor secondOther = others.get(1).actor();
		Game disconnected = game.markDisconnected(firstOther);

		Game after = disconnected.handleTimeout(disconnected.getCurrentRound().actionDeadlineAt(), new Random(1));

		assertThat(after.getCurrentRound().lead()).isEqualTo(secondOther);
	}

	@Test
	void inProgressTimeoutAutoPasses() {
		Game game = start(9);
		Actor lead = game.getCurrentRound().lead();
		Card card = game.findPlayer(lead).orElseThrow().hand().cards().get(0);
		Game opened = game.play(lead, List.of(card), Rank.QUEEN, NOW);
		Actor current = opened.getCurrentRound().currentPlayer();
		Instant deadline = opened.getCurrentRound().actionDeadlineAt();
		assertThat(deadline).isNotNull();

		Game after = opened.handleTimeout(deadline, new Random(1));

		assertThat(after.getCurrentRound().currentPlayer()).isNotEqualTo(current);
		assertThat(after.getCurrentRound().isInProgress()).isTrue();
		assertThat(after.getCurrentRound().pile().cardCount()).isEqualTo(1);
	}

	@Test
	void inProgressRoundTimeoutAutoPassesViaState() {
		Game game = start(11);
		Actor lead = game.getCurrentRound().lead();
		Card card = game.findPlayer(lead).orElseThrow().hand().cards().get(0);
		Game opened = game.play(lead, List.of(card), Rank.KING, NOW);
		Round round = opened.getCurrentRound();
		Actor current = round.currentPlayer();

		Round after = round.handleTimeout(
				opened.getPlayers().stream().map(Player::actor).toList(),
				opened.getLastResolvedPlays(),
				opened.getSettings().turnTimeout(),
				round.actionDeadlineAt(),
				new Random(1));

		assertThat(after.currentPlayer()).isNotEqualTo(current);
		assertThat(after.isInProgress()).isTrue();
	}
}
