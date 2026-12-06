package com.palashvishwas.games.spring_bluff.game.domain.model;

import java.util.List;
import java.util.Objects;

import com.palashvishwas.games.spring_bluff.cards.domain.model.Card;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

/** Cards held by one player. Immutable. */
public final class Hand {

	private final List<Card> cards;

	private Hand(List<Card> cards) {
		this.cards = List.copyOf(cards);
	}

	public static Hand empty() {
		return new Hand(List.of());
	}

	public static Hand of(List<Card> cards) {
		if (cards == null) {
			throw new ValidationException("Cards are required");
		}
		return new Hand(cards);
	}

	public List<Card> cards() {
		return cards;
	}

	public int count() {
		return cards.size();
	}

	public boolean isEmpty() {
		return cards.isEmpty();
	}

	public boolean contains(Card card) {
		return cards.contains(card);
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		return other instanceof Hand hand && cards.equals(hand.cards);
	}

	@Override
	public int hashCode() {
		return Objects.hash(cards);
	}
}
