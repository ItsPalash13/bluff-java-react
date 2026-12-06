package com.palashvishwas.games.spring_bluff.cards.domain.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

/**
 * An ordered pile of {@link Card}s. Index 0 is the top of the deck.
 */
public final class Deck {

	private final List<Card> cards;

	private Deck(List<Card> cards) {
		this.cards = List.copyOf(cards);
	}

	public static Deck empty() {
		return new Deck(List.of());
	}

	public static Deck of(List<Card> cards) {
		if (cards == null) {
			throw new ValidationException("Cards are required");
		}
		return new Deck(cards);
	}

	/**
	 * Builds a standard 52-card French deck (no jokers), ordered by suit then rank.
	 */
	public static Deck standard52() {
		List<Card> cards = new ArrayList<>(52);
		for (Suit suit : Suit.values()) {
			for (Rank rank : Rank.values()) {
				cards.add(Card.of(rank, suit));
			}
		}
		return new Deck(cards);
	}

	public List<Card> cards() {
		return cards;
	}

	public int size() {
		return cards.size();
	}

	public boolean isEmpty() {
		return cards.isEmpty();
	}

	public Card peekTop() {
		ensureNotEmpty();
		return cards.get(0);
	}

	public Card peekBottom() {
		ensureNotEmpty();
		return cards.get(cards.size() - 1);
	}

	public Card cardAt(int index) {
		ensureIndexInRange(index);
		return cards.get(index);
	}

	public List<Card> asMutableList() {
		return new ArrayList<>(cards);
	}

	public List<Card> asUnmodifiableList() {
		return Collections.unmodifiableList(cards);
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		if (!(other instanceof Deck deck)) {
			return false;
		}
		return cards.equals(deck.cards);
	}

	@Override
	public int hashCode() {
		return Objects.hash(cards);
	}

	private void ensureNotEmpty() {
		if (cards.isEmpty()) {
			throw new ValidationException("Deck is empty");
		}
	}

	private void ensureIndexInRange(int index) {
		if (index < 0 || index >= cards.size()) {
			throw new ValidationException("Card index out of range: " + index);
		}
	}
}
