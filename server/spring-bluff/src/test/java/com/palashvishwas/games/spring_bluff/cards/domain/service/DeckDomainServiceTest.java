package com.palashvishwas.games.spring_bluff.cards.domain.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.palashvishwas.games.spring_bluff.cards.domain.model.Card;
import com.palashvishwas.games.spring_bluff.cards.domain.model.Deck;
import com.palashvishwas.games.spring_bluff.cards.domain.model.Rank;
import com.palashvishwas.games.spring_bluff.cards.domain.model.Suit;
import com.palashvishwas.games.spring_bluff.cards.domain.service.DeckDomainService.DealResult;
import com.palashvishwas.games.spring_bluff.cards.domain.service.DeckDomainService.DrawOneResult;
import com.palashvishwas.games.spring_bluff.cards.domain.service.DeckDomainService.DrawResult;
import com.palashvishwas.games.spring_bluff.cards.domain.service.DeckDomainService.SplitResult;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

class DeckDomainServiceTest {

	private DeckDomainService service;
	private Deck smallDeck;

	@BeforeEach
	void setUp() {
		service = new DeckDomainService();
		smallDeck = Deck.of(List.of(
				Card.of(Rank.ACE, Suit.SPADES),
				Card.of(Rank.TWO, Suit.SPADES),
				Card.of(Rank.THREE, Suit.SPADES),
				Card.of(Rank.FOUR, Suit.SPADES)));
	}

	@Test
	void shufflePreservesCardsAndUsesSeed() {
		Deck original = Deck.standard52();
		Deck shuffled = service.shuffle(original, new Random(42L));
		Deck sameSeed = service.shuffle(original, new Random(42L));

		assertThat(shuffled.cards()).containsExactlyInAnyOrderElementsOf(original.cards());
		assertThat(shuffled.cards()).isEqualTo(sameSeed.cards());
		assertThat(shuffled.cards()).isNotEqualTo(original.cards());
		assertThat(original.cards()).hasSize(52);
	}

	@Test
	void cutMovesBottomHalfToTop() {
		Deck cut = service.cut(smallDeck, 2);

		assertThat(cut.cards()).containsExactly(
				Card.of(Rank.THREE, Suit.SPADES),
				Card.of(Rank.FOUR, Suit.SPADES),
				Card.of(Rank.ACE, Suit.SPADES),
				Card.of(Rank.TWO, Suit.SPADES));
	}

	@Test
	void cutAtZeroOrEndLeavesOrderUnchanged() {
		assertThat(service.cut(smallDeck, 0)).isEqualTo(smallDeck);
		assertThat(service.cut(smallDeck, 4).cards()).isEqualTo(smallDeck.cards());
	}

	@Test
	void splitDividesAtIndex() {
		SplitResult split = service.split(smallDeck, 1);

		assertThat(split.left().cards()).containsExactly(Card.of(Rank.ACE, Suit.SPADES));
		assertThat(split.right().cards()).containsExactly(
				Card.of(Rank.TWO, Suit.SPADES),
				Card.of(Rank.THREE, Suit.SPADES),
				Card.of(Rank.FOUR, Suit.SPADES));
	}

	@Test
	void splitIntoDealsRoundRobin() {
		List<Deck> piles = service.splitInto(smallDeck, 3);

		assertThat(piles).hasSize(3);
		assertThat(piles.get(0).cards()).containsExactly(
				Card.of(Rank.ACE, Suit.SPADES),
				Card.of(Rank.FOUR, Suit.SPADES));
		assertThat(piles.get(1).cards()).containsExactly(Card.of(Rank.TWO, Suit.SPADES));
		assertThat(piles.get(2).cards()).containsExactly(Card.of(Rank.THREE, Suit.SPADES));
	}

	@Test
	void dealAllCardsToHands() {
		List<Deck> hands = service.deal(Deck.standard52(), 4);

		assertThat(hands).hasSize(4);
		assertThat(hands).allMatch(hand -> hand.size() == 13);
		assertThat(hands.stream().mapToInt(Deck::size).sum()).isEqualTo(52);
	}

	@Test
	void dealLimitedCardsPerHandLeavesRemainder() {
		DealResult result = service.deal(smallDeck, 2, 1);

		assertThat(result.hands()).hasSize(2);
		assertThat(result.hands().get(0).cards()).containsExactly(Card.of(Rank.ACE, Suit.SPADES));
		assertThat(result.hands().get(1).cards()).containsExactly(Card.of(Rank.TWO, Suit.SPADES));
		assertThat(result.remaining().cards()).containsExactly(
				Card.of(Rank.THREE, Suit.SPADES),
				Card.of(Rank.FOUR, Suit.SPADES));
	}

	@Test
	void drawTakesFromTop() {
		DrawResult result = service.draw(smallDeck, 2);

		assertThat(result.drawn().cards()).containsExactly(
				Card.of(Rank.ACE, Suit.SPADES),
				Card.of(Rank.TWO, Suit.SPADES));
		assertThat(result.remaining().size()).isEqualTo(2);
	}

	@Test
	void drawOneReturnsSingleCard() {
		DrawOneResult result = service.drawOne(smallDeck);

		assertThat(result.card()).isEqualTo(Card.of(Rank.ACE, Suit.SPADES));
		assertThat(result.remaining().size()).isEqualTo(3);
	}

	@Test
	void placeOnTopAndBottom() {
		Card jokerStandIn = Card.of(Rank.KING, Suit.HEARTS);

		Deck onTop = service.placeOnTop(smallDeck, List.of(jokerStandIn));
		Deck onBottom = service.placeOnBottom(smallDeck, List.of(jokerStandIn));

		assertThat(onTop.peekTop()).isEqualTo(jokerStandIn);
		assertThat(onBottom.peekBottom()).isEqualTo(jokerStandIn);
	}

	@Test
	void combineConcatenatesInOrder() {
		Deck a = Deck.of(List.of(Card.of(Rank.ACE, Suit.HEARTS)));
		Deck b = Deck.of(List.of(Card.of(Rank.KING, Suit.CLUBS)));

		Deck combined = service.combine(a, b);

		assertThat(combined.cards()).containsExactly(
				Card.of(Rank.ACE, Suit.HEARTS),
				Card.of(Rank.KING, Suit.CLUBS));
	}

	@Test
	void rejectsInvalidArguments() {
		assertThatThrownBy(() -> service.shuffle(null, new Random())).isInstanceOf(ValidationException.class);
		assertThatThrownBy(() -> service.cut(smallDeck, -1)).isInstanceOf(ValidationException.class);
		assertThatThrownBy(() -> service.splitInto(smallDeck, 0)).isInstanceOf(ValidationException.class);
		assertThatThrownBy(() -> service.draw(smallDeck, 5)).isInstanceOf(ValidationException.class);
	}
}
