package com.palashvishwas.games.spring_bluff.cards.domain.model;

import java.util.Objects;

import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

/**
 * A single playing card identified by {@link Rank} and {@link Suit}.
 */
public final class Card {

	private final Rank rank;
	private final Suit suit;

	private Card(Rank rank, Suit suit) {
		this.rank = rank;
		this.suit = suit;
	}

	public static Card of(Rank rank, Suit suit) {
		if (rank == null) {
			throw new ValidationException("Rank is required");
		}
		if (suit == null) {
			throw new ValidationException("Suit is required");
		}
		return new Card(rank, suit);
	}

	public Rank getRank() {
		return rank;
	}

	public Suit getSuit() {
		return suit;
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		if (!(other instanceof Card card)) {
			return false;
		}
		return rank == card.rank && suit == card.suit;
	}

	@Override
	public int hashCode() {
		return Objects.hash(rank, suit);
	}

	@Override
	public String toString() {
		return rank + " of " + suit;
	}
}
