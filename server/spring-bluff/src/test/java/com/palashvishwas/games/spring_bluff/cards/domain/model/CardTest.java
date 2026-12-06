package com.palashvishwas.games.spring_bluff.cards.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

class CardTest {

	@Test
	void ofCreatesCardWithRankAndSuit() {
		Card card = Card.of(Rank.ACE, Suit.SPADES);

		assertThat(card.getRank()).isEqualTo(Rank.ACE);
		assertThat(card.getSuit()).isEqualTo(Suit.SPADES);
		assertThat(card.toString()).isEqualTo("ACE of SPADES");
	}

	@Test
	void ofRejectsNullRankOrSuit() {
		assertThatThrownBy(() -> Card.of(null, Suit.HEARTS)).isInstanceOf(ValidationException.class);
		assertThatThrownBy(() -> Card.of(Rank.KING, null)).isInstanceOf(ValidationException.class);
	}

	@Test
	void equalsByRankAndSuit() {
		assertThat(Card.of(Rank.TEN, Suit.CLUBS)).isEqualTo(Card.of(Rank.TEN, Suit.CLUBS));
		assertThat(Card.of(Rank.TEN, Suit.CLUBS)).isNotEqualTo(Card.of(Rank.TEN, Suit.HEARTS));
	}
}
