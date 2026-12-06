package com.palashvishwas.games.spring_bluff.cards.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

class DeckTest {

	@Test
	void standard52HasFiftyTwoUniqueCards() {
		Deck deck = Deck.standard52();

		assertThat(deck.size()).isEqualTo(52);
		assertThat(deck.cards()).doesNotHaveDuplicates();
		assertThat(deck.peekTop()).isEqualTo(Card.of(Rank.ACE, Suit.CLUBS));
		assertThat(deck.peekBottom()).isEqualTo(Card.of(Rank.KING, Suit.SPADES));
	}

	@Test
	void emptyDeckRejectsPeek() {
		assertThatThrownBy(() -> Deck.empty().peekTop()).isInstanceOf(ValidationException.class);
	}

	@Test
	void ofRejectsNullList() {
		assertThatThrownBy(() -> Deck.of(null)).isInstanceOf(ValidationException.class);
	}

	@Test
	void cardsAreImmutableView() {
		Deck deck = Deck.of(List.of(Card.of(Rank.ACE, Suit.HEARTS)));

		assertThatThrownBy(() -> deck.cards().add(Card.of(Rank.TWO, Suit.HEARTS)))
				.isInstanceOf(UnsupportedOperationException.class);
	}
}
