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

class PassAndFlushTest {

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

	private Game openRound(Game game) {
		Actor lead = game.getCurrentRound().lead();
		Card card = game.findPlayer(lead).orElseThrow().hand().cards().get(0);
		return game.play(lead, List.of(card), Rank.ACE, NOW);
	}

	@Test
	void cannotPassOnNewRound() {
		Game game = start(1);
		Actor lead = game.getCurrentRound().lead();
		assertThatThrownBy(() -> game.pass(lead, NOW)).isInstanceOf(ConflictException.class);
	}

	@Test
	void passAdvancesTurnAndRecordsPasser() {
		Game opened = openRound(start(11));
		Actor current = opened.getCurrentRound().currentPlayer();
		int outBefore = opened.getOutOfPlay().size();

		Game after = opened.pass(current, NOW);

		assertThat(after.getCurrentRound().isInProgress()).isTrue();
		assertThat(after.getCurrentRound().currentPlayer()).isNotEqualTo(current);
		assertThat(after.getCurrentRound().passedSinceLastPlay()).containsExactly(current);
		assertThat(after.getCurrentRound().pile().cardCount()).isEqualTo(1);
		assertThat(after.getOutOfPlay()).hasSize(outBefore);
	}

	@Test
	void playResetsPassCircle() {
		Game opened = openRound(start(12));
		Actor first = opened.getCurrentRound().currentPlayer();
		Game afterPass = opened.pass(first, NOW);
		Actor second = afterPass.getCurrentRound().currentPlayer();
		Card card = afterPass.findPlayer(second).orElseThrow().hand().cards().get(0);

		Game afterPlay = afterPass.play(second, List.of(card), null, NOW);

		assertThat(afterPlay.getCurrentRound().isInProgress()).isTrue();
		assertThat(afterPlay.getCurrentRound().passedSinceLastPlay()).isEmpty();
	}

	@Test
	void fullPassCircleIncludingLastPlayerFlushes() {
		Game opened = openRound(start(21));
		Actor lastPlayer = opened.getCurrentRound().pile().lastPlay().orElseThrow().actor();
		int outBefore = opened.getOutOfPlay().size();

		Actor a = opened.getCurrentRound().currentPlayer();
		Game g1 = opened.pass(a, NOW);
		assertThat(g1.getCurrentRound().isInProgress()).isTrue();

		Actor b = g1.getCurrentRound().currentPlayer();
		Game g2 = g1.pass(b, NOW);
		assertThat(g2.getCurrentRound().isInProgress()).isTrue();
		assertThat(g2.getCurrentRound().currentPlayer()).isEqualTo(lastPlayer);

		Game flushed = g2.pass(lastPlayer, NOW);

		assertThat(flushed.getCurrentRound().isNewRound()).isTrue();
		assertThat(flushed.getCurrentRound().lead()).isEqualTo(lastPlayer);
		assertThat(flushed.getCurrentRound().pile().isEmpty()).isTrue();
		assertThat(flushed.getOutOfPlay()).hasSize(outBefore + 1);
		assertThat(flushed.getLastResolvedPlays().cardCount()).isEqualTo(1);
	}

	@Test
	void autoPassOnTimeoutCanCompleteCircle() {
		Game opened = openRound(start(31));
		int outBefore = opened.getOutOfPlay().size();

		Game g1 = opened.pass(opened.getCurrentRound().currentPlayer(), NOW);
		Game g2 = g1.pass(g1.getCurrentRound().currentPlayer(), NOW);
		assertThat(g2.getCurrentRound().isInProgress()).isTrue();

		Instant deadline = g2.getCurrentRound().actionDeadlineAt();
		assertThat(deadline).isNotNull();
		Game flushed = g2.handleTimeout(deadline, new Random(1));

		assertThat(flushed.getCurrentRound().isNewRound()).isTrue();
		assertThat(flushed.getOutOfPlay().size()).isGreaterThan(outBefore);
	}

	@Test
	void currentPlayerLeaveAutoPasses() {
		Game opened = openRound(start(41));
		Actor current = opened.getCurrentRound().currentPlayer();

		Game after = opened.removePlayer(current, NOW, new Random(2));

		assertThat(after.hasPlayer(current)).isFalse();
		assertThat(after.getCurrentRound().isInProgress()).isTrue();
		assertThat(after.getCurrentRound().passedSinceLastPlay()).doesNotContain(current);
		assertThat(after.getCurrentRound().passedSinceLastPlay()).isEmpty();
	}

	@Test
	void currentPlayerLeaveWhenOthersAlreadyPassedFlushes() {
		Game opened = openRound(start(42));
		Actor lastPlayer = opened.getCurrentRound().pile().lastPlay().orElseThrow().actor();
		int outBefore = opened.getOutOfPlay().size();

		Game g1 = opened.pass(opened.getCurrentRound().currentPlayer(), NOW);
		Game g2 = g1.pass(g1.getCurrentRound().currentPlayer(), NOW);
		assertThat(g2.getCurrentRound().currentPlayer()).isEqualTo(lastPlayer);
		int leaverHand = g2.findPlayer(lastPlayer).orElseThrow().hand().count();

		// B and C already passed; last player (current) leaves → remaining both already passed → flush
		Game flushed = g2.removePlayer(lastPlayer, NOW, new Random(3));

		assertThat(flushed.hasPlayer(lastPlayer)).isFalse();
		assertThat(flushed.getCurrentRound().isNewRound()).isTrue();
		assertThat(flushed.getOutOfPlay().size()).isEqualTo(outBefore + leaverHand + 1);
	}

	@Test
	void nonCurrentLeaveDoesNotCountAsPass() {
		Game opened = openRound(start(51));
		Actor lastPlayer = opened.getCurrentRound().pile().lastPlay().orElseThrow().actor();
		Actor current = opened.getCurrentRound().currentPlayer();
		assertThat(lastPlayer).isNotEqualTo(current);

		Game after = opened.removePlayer(lastPlayer, NOW, new Random(4));

		assertThat(after.hasPlayer(lastPlayer)).isFalse();
		assertThat(after.getCurrentRound().isInProgress()).isTrue();
		assertThat(after.getCurrentRound().currentPlayer()).isEqualTo(current);
		assertThat(after.getCurrentRound().passedSinceLastPlay()).isEmpty();
	}
}
