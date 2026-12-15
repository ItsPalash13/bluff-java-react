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

class ChallengeTest {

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

	private Game openWithClaim(Game game, Rank claim) {
		Actor lead = game.getCurrentRound().lead();
		Card card = game.findPlayer(lead).orElseThrow().hand().cards().get(0);
		return game.play(lead, List.of(card), claim, NOW);
	}

	private Card cardOfRank(Game game, Actor actor, Rank rank) {
		return game.findPlayer(actor).orElseThrow().hand().cards().stream()
				.filter(card -> card.getRank() == rank)
				.findFirst()
				.orElseThrow();
	}

	@Test
	void cannotChallengeOwnPlay() {
		Game opened = openWithClaim(start(1), Rank.ACE);
		Actor last = opened.getCurrentRound().pile().lastPlay().orElseThrow().actor();
		assertThatThrownBy(() -> opened.challenge(last, NOW)).isInstanceOf(ConflictException.class);
	}

	@Test
	void cannotChallengeOnNewRound() {
		Game game = start(2);
		Actor other = game.getPlayers().stream()
				.map(Player::actor)
				.filter(a -> !a.equals(game.getCurrentRound().lead()))
				.findFirst()
				.orElseThrow();
		assertThatThrownBy(() -> game.challenge(other, NOW)).isInstanceOf(ConflictException.class);
	}

	@Test
	void caughtBluffGivesPileToLastPlayerAndChallengerLeads() {
		Game game = start(7);
		Actor lead = game.getCurrentRound().lead();
		// Claim ACE but play a non-ACE if possible; else claim a rank the card is not.
		Card card = game.findPlayer(lead).orElseThrow().hand().cards().get(0);
		Rank real = card.getRank();
		Rank claim = real == Rank.ACE ? Rank.KING : Rank.ACE;
		Game opened = game.play(lead, List.of(card), claim, NOW);
		Actor challenger = opened.getCurrentRound().currentPlayer();
		int lastHandBefore = opened.findPlayer(lead).orElseThrow().hand().count();
		int pileSize = opened.getCurrentRound().pile().cardCount();

		Game after = opened.challenge(challenger, NOW);

		assertThat(after.getCurrentRound().isNewRound()).isTrue();
		assertThat(after.getCurrentRound().lead()).isEqualTo(challenger);
		assertThat(after.getCurrentRound().pile().isEmpty()).isTrue();
		assertThat(after.findPlayer(lead).orElseThrow().hand().count()).isEqualTo(lastHandBefore + pileSize);
		assertThat(after.getLastResolvedPlays().cardCount()).isEqualTo(pileSize);
	}

	@Test
	void honestPlayGivesPileToChallengerAndLastPlayerLeads() {
		Game game = start(11);
		Actor lead = game.getCurrentRound().lead();
		Card matching = null;
		Rank claim = null;
		for (Rank rank : Rank.values()) {
			try {
				matching = cardOfRank(game, lead, rank);
				claim = rank;
				break;
			} catch (RuntimeException ignored) {
				// try next rank
			}
		}
		assertThat(matching).isNotNull();
		Game opened = game.play(lead, List.of(matching), claim, NOW);
		Actor challenger = opened.getPlayers().stream()
				.map(Player::actor)
				.filter(a -> !a.equals(lead))
				.findFirst()
				.orElseThrow();
		int challengerBefore = opened.findPlayer(challenger).orElseThrow().hand().count();
		int pileSize = opened.getCurrentRound().pile().cardCount();

		Game after = opened.challenge(challenger, NOW);

		assertThat(after.getCurrentRound().isNewRound()).isTrue();
		assertThat(after.getCurrentRound().lead()).isEqualTo(lead);
		assertThat(after.findPlayer(challenger).orElseThrow().hand().count())
				.isEqualTo(challengerBefore + pileSize);
	}

	@Test
	void anyNonLastPlayerMayChallenge() {
		Game opened = openWithClaim(start(21), Rank.QUEEN);
		Actor last = opened.getCurrentRound().pile().lastPlay().orElseThrow().actor();
		Actor current = opened.getCurrentRound().currentPlayer();
		Actor third = opened.getPlayers().stream()
				.map(Player::actor)
				.filter(a -> !a.equals(last) && !a.equals(current))
				.findFirst()
				.orElseThrow();

		Game after = opened.challenge(third, NOW);

		assertThat(after.getCurrentRound().isNewRound()).isTrue();
		assertThat(after.hasPlayer(third)).isTrue();
	}
}
