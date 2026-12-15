package com.palashvishwas.games.spring_bluff.game.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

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

class WinnerSettlementTest {

	private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
	private final DeckDomainService deckService = new DeckDomainService();

	private Game startThree(long seed) {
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
	void passDoesNotPromotePendingEmpty() {
		Game opened = openWithLastCard(startThree(3));
		Actor emptied = opened.getCurrentRound().pile().lastPlay().orElseThrow().actor();
		Actor passer = opened.getCurrentRound().currentPlayer();

		Game afterPass = opened.pass(passer, NOW);

		assertThat(afterPass.pendingEmptyActor()).isEqualTo(emptied);
		assertThat(afterPass.getWinners()).isEmpty();
		assertThat(afterPass.findPlayer(emptied).orElseThrow().status()).isEqualTo(PlayerStatus.ACTIVE);
		assertThat(afterPass.isInProgress()).isTrue();
	}

	@Test
	void coveringPlayPromotesPendingEmpty() {
		Game opened = openWithLastCard(startThree(5));
		Actor emptied = opened.getCurrentRound().pile().lastPlay().orElseThrow().actor();
		Actor coverer = opened.getCurrentRound().currentPlayer();
		Card cover = opened.findPlayer(coverer).orElseThrow().hand().cards().get(0);

		Game after = opened.play(coverer, List.of(cover), null, NOW);

		assertThat(after.getWinners()).containsExactly(emptied);
		assertThat(after.findPlayer(emptied).orElseThrow().status()).isEqualTo(PlayerStatus.OUT);
		assertThat(after.pendingEmptyActor()).isNull();
		assertThat(after.isInProgress()).isTrue();
	}

	@Test
	void flushPromotesPendingEmptyAndReseatsLead() {
		Game opened = openWithLastCard(startThree(9));
		Actor emptied = opened.getCurrentRound().pile().lastPlay().orElseThrow().actor();
		Game g = opened;
		// Other players pass; emptied seat auto-passes when the turn reaches them.
		for (int i = 0; i < 4 && g.isInProgress() && g.getCurrentRound().isInProgress(); i++) {
			Actor current = g.getCurrentRound().currentPlayer();
			g = g.pass(current, NOW);
		}

		assertThat(g.getCurrentRound().isNewRound()).isTrue();
		assertThat(g.getWinners()).containsExactly(emptied);
		assertThat(g.findPlayer(emptied).orElseThrow().status()).isEqualTo(PlayerStatus.OUT);
		assertThat(g.getCurrentRound().lead()).isNotEqualTo(emptied);
		assertThat(g.isInProgress()).isTrue();
	}

	@Test
	void emptyHandCurrentPlayerAutoPassesTowardFlush() {
		Game opened = openWithLastCard(startThree(27));
		Actor emptied = opened.getCurrentRound().pile().lastPlay().orElseThrow().actor();
		Actor first = opened.getCurrentRound().currentPlayer();
		assertThat(first).isNotEqualTo(emptied);

		Game afterFirst = opened.pass(first, NOW);
		Actor second = afterFirst.getCurrentRound().currentPlayer();
		assertThat(second).isNotEqualTo(emptied);

		Game afterSecond = afterFirst.pass(second, NOW);

		// Emptied player's turn auto-passed → flush + promote.
		assertThat(afterSecond.getCurrentRound().isNewRound()).isTrue();
		assertThat(afterSecond.getWinners()).contains(emptied);
		assertThat(afterSecond.findPlayer(emptied).orElseThrow().status()).isEqualTo(PlayerStatus.OUT);
	}

	@Test
	void honestChallengePromotesEmptyLastPlayer() {
		Game game = startThree(11);
		Actor lead = game.getCurrentRound().lead();
		Card only = Card.of(Rank.ACE, Suit.SPADES);
		Game ready = game.withPlayerHand(lead, List.of(only));
		Game opened = ready.play(lead, List.of(only), Rank.ACE, NOW);
		Actor challenger = opened.getCurrentRound().currentPlayer();

		Game after = opened.challenge(challenger, NOW);

		assertThat(after.getWinners()).containsExactly(lead);
		assertThat(after.findPlayer(lead).orElseThrow().status()).isEqualTo(PlayerStatus.OUT);
		assertThat(after.getCurrentRound().lead()).isNotEqualTo(lead);
		assertThat(after.findPlayer(challenger).orElseThrow().hand().count()).isGreaterThan(0);
	}

	@Test
	void caughtBluffKeepsEmptyPlayerInGame() {
		Game game = startThree(13);
		Actor lead = game.getCurrentRound().lead();
		Card only = Card.of(Rank.KING, Suit.HEARTS);
		Game ready = game.withPlayerHand(lead, List.of(only));
		Game opened = ready.play(lead, List.of(only), Rank.ACE, NOW);
		Actor challenger = opened.getCurrentRound().currentPlayer();

		Game after = opened.challenge(challenger, NOW);

		assertThat(after.getWinners()).isEmpty();
		assertThat(after.findPlayer(lead).orElseThrow().status()).isEqualTo(PlayerStatus.ACTIVE);
		assertThat(after.findPlayer(lead).orElseThrow().hand().count()).isEqualTo(1);
		assertThat(after.getCurrentRound().lead()).isEqualTo(challenger);
	}

	@Test
	void leadAutoWinOnNewRoundAfterFlush() {
		Game opened = openWithLastCard(startThree(19));
		Actor emptied = opened.getCurrentRound().pile().lastPlay().orElseThrow().actor();
		Actor nextLead = opened.getCurrentRound().currentPlayer();
		Game primed = opened.withPlayerHand(
				nextLead,
				List.of(Card.of(Rank.QUEEN, Suit.CLUBS), Card.of(Rank.QUEEN, Suit.DIAMONDS)));

		Game g = primed;
		for (int i = 0; i < 4 && g.isInProgress() && g.getCurrentRound().isInProgress(); i++) {
			g = g.pass(g.getCurrentRound().currentPlayer(), NOW);
		}

		assertThat(g.getWinners()).contains(emptied);
		assertThat(g.getWinners()).contains(nextLead);
		assertThat(g.findPlayer(nextLead).orElseThrow().status()).isEqualTo(PlayerStatus.OUT);
		assertThat(g.getStatus()).isEqualTo(GameStatus.FINISHED);
		assertThat(g.getWinners()).hasSize(3);
		assertThat(g.playingActors()).isEmpty();
	}

	@Test
	void gameEndsWhenFewerThanTwoStillPlayingAfterPromote() {
		Game game = Game.start(
				1L,
				"ABCDEF",
				GameSettings.of(13),
				List.of(
						new GameParticipant(UserActor.of(1L), "A"),
						new GameParticipant(UserActor.of(2L), "B")),
				deckService,
				new Random(23),
				NOW);
		Actor lead = game.getCurrentRound().lead();
		Actor other = game.getPlayers().stream()
				.map(Player::actor)
				.filter(a -> !a.equals(lead))
				.findFirst()
				.orElseThrow();
		Game opened = game
				.withPlayerHand(lead, List.of(Card.of(Rank.ACE, Suit.CLUBS)))
				.play(lead, List.of(Card.of(Rank.ACE, Suit.CLUBS)), Rank.ACE, NOW);
		Game after = opened.challenge(other, NOW);

		assertThat(after.getStatus()).isEqualTo(GameStatus.FINISHED);
		assertThat(after.getWinners()).containsExactly(lead, other);
	}

	/** Lead plays their only card so they become pending empty. */
	private Game openWithLastCard(Game game) {
		Actor lead = game.getCurrentRound().lead();
		Card only = Card.of(Rank.ACE, Suit.DIAMONDS);
		return game.withPlayerHand(lead, List.of(only)).play(lead, List.of(only), Rank.ACE, NOW);
	}
}
