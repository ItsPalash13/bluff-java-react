package com.palashvishwas.games.spring_bluff.game.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.palashvishwas.games.spring_bluff.cards.domain.model.Card;
import com.palashvishwas.games.spring_bluff.cards.domain.service.DeckDomainService;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.UserActor;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

class GameTest {

	private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

	private final DeckDomainService deckService = new DeckDomainService();

	private static List<GameParticipant> participants(int count) {
		List<GameParticipant> result = new ArrayList<>();
		for (int i = 1; i <= count; i++) {
			result.add(new GameParticipant(UserActor.of((long) i), "P" + i));
		}
		return result;
	}

	private Game start(int players, int cardsPerPlayer, long seed) {
		return Game.start(1L, "ABCDEF", GameSettings.of(cardsPerPlayer), participants(players),
				deckService, new Random(seed), NOW);
	}

	private static Set<Card> allCards(Game game) {
		Set<Card> cards = new HashSet<>(game.getOutOfPlay());
		game.getPlayers().forEach(player -> cards.addAll(player.hand().cards()));
		return cards;
	}

	@Test
	void startDealsEqualHandsAndKeepsRemainderOutOfPlay() {
		Game game = start(3, 13, 7);

		assertThat(game.getStatus()).isEqualTo(GameStatus.IN_PROGRESS);
		assertThat(game.getPlayers()).hasSize(3);
		assertThat(game.getPlayers()).allSatisfy(player -> {
			assertThat(player.hand().count()).isEqualTo(13);
			assertThat(player.status()).isEqualTo(PlayerStatus.ACTIVE);
		});
		assertThat(game.getOutOfPlay()).hasSize(13);
	}

	@Test
	void startUsesEachCardOfTheDeckExactlyOnce() {
		Game game = start(4, 13, 3);

		assertThat(game.getOutOfPlay()).isEmpty();
		assertThat(allCards(game)).hasSize(52);
	}

	@Test
	void startWithFewerCardsLeavesTheRestOutOfPlay() {
		Game game = start(2, 13, 11);

		assertThat(game.getOutOfPlay()).hasSize(26);
		assertThat(allCards(game)).hasSize(52);
	}

	@Test
	void startPicksLeadFromSeatedPlayersInANewRound() {
		Game game = start(4, 13, 21);

		assertThat(game.getCurrentRound().status()).isEqualTo(RoundStatus.NEW_ROUND);
		assertThat(game.hasPlayer(game.getCurrentRound().lead())).isTrue();
	}

	@Test
	void leadIsRandomAcrossSeeds() {
		Set<Actor> leads = new HashSet<>();
		for (long seed = 0; seed < 50; seed++) {
			leads.add(start(4, 13, seed).getCurrentRound().lead());
		}

		assertThat(leads).hasSizeGreaterThan(1);
	}

	@Test
	void startIsDeterministicForTheSameSeed() {
		Game first = start(3, 13, 99);
		Game second = start(3, 13, 99);

		assertThat(first.getPlayers()).isEqualTo(second.getPlayers());
		assertThat(first.getCurrentRound()).isEqualTo(second.getCurrentRound());
	}

	@Test
	void startRejectsTooManyCardsForPlayerCount() {
		assertThatThrownBy(() -> start(4, 26, 1)).isInstanceOf(ValidationException.class);
	}

	@Test
	void startRejectsFewerThanTwoOrMoreThanFourPlayers() {
		assertThatThrownBy(() -> start(1, 13, 1)).isInstanceOf(ValidationException.class);
		assertThatThrownBy(() -> start(5, 13, 1)).isInstanceOf(ValidationException.class);
	}

	@Test
	void startRejectsDuplicateParticipants() {
		GameParticipant same = new GameParticipant(UserActor.of(1L), "A");

		assertThatThrownBy(() -> Game.start(1L, "ABCDEF", GameSettings.of(13), List.of(same, same),
				deckService, new Random(1), NOW)).isInstanceOf(ValidationException.class);
	}

	@Test
	void disconnectAndReconnectToggleStatus() {
		Game game = start(3, 13, 1);
		Actor actor = UserActor.of(2L);

		Game disconnected = game.markDisconnected(actor);
		assertThat(disconnected.findPlayer(actor).orElseThrow().status()).isEqualTo(PlayerStatus.DISCONNECTED);
		assertThat(disconnected.markDisconnected(actor)).isSameAs(disconnected);

		Game reconnected = disconnected.markConnected(actor);
		assertThat(reconnected.findPlayer(actor).orElseThrow().status()).isEqualTo(PlayerStatus.ACTIVE);
	}

	@Test
	void removingAPlayerMovesTheirHandOutOfPlay() {
		Game game = start(3, 13, 5);
		Actor leaving = UserActor.of(2L);
		List<Card> theirCards = game.findPlayer(leaving).orElseThrow().hand().cards();

		Game after = game.removePlayer(leaving, new Random(1));

		assertThat(after.hasPlayer(leaving)).isFalse();
		assertThat(after.getPlayers()).hasSize(2);
		assertThat(after.getStatus()).isEqualTo(GameStatus.IN_PROGRESS);
		assertThat(after.getOutOfPlay()).hasSize(13 + 13).containsAll(theirCards);
		assertThat(allCards(after)).hasSize(52);
	}

	@Test
	void removingTheLeadPicksAnotherLeadFromRemainingPlayers() {
		Game game = start(3, 13, 8);
		Actor lead = game.getCurrentRound().lead();

		Game after = game.removePlayer(lead, new Random(1));

		assertThat(after.getCurrentRound().lead()).isNotEqualTo(lead);
		assertThat(after.hasPlayer(after.getCurrentRound().lead())).isTrue();
	}

	@Test
	void removingANonLeadKeepsTheLead() {
		Game game = start(3, 13, 8);
		Actor lead = game.getCurrentRound().lead();
		Actor other = game.getPlayers().stream().map(Player::actor).filter(a -> !a.equals(lead)).findFirst().orElseThrow();

		Game after = game.removePlayer(other, new Random(1));

		assertThat(after.getCurrentRound().lead()).isEqualTo(lead);
	}

	@Test
	void fallingBelowTwoPlayersEndsTheGame() {
		Game game = start(2, 13, 4);

		Game after = game.removePlayer(UserActor.of(1L), new Random(1));

		assertThat(after.getStatus()).isEqualTo(GameStatus.FINISHED);
		assertThat(after.getPlayers()).hasSize(1);
		assertThat(after.getWinners()).containsExactly(after.getPlayers().get(0).actor());
	}

	@Test
	void removingSomeoneNotSeatedChangesNothing() {
		Game game = start(2, 13, 4);

		assertThat(game.removePlayer(UserActor.of(99L), new Random(1))).isSameAs(game);
	}

	@Test
	void abortedGameIgnoresFurtherChanges() {
		Game aborted = start(2, 13, 4).removePlayer(UserActor.of(1L), new Random(1));

		assertThat(aborted.removePlayer(UserActor.of(2L), new Random(1))).isSameAs(aborted);
		assertThat(aborted.markDisconnected(UserActor.of(2L))).isSameAs(aborted);
	}
}
