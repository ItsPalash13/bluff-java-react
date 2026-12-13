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

	/**
	 * True when the hand has 1..{@code maxCards} cards and every card shares one rank
	 * (lead auto-win shortcut).
	 */
	public boolean isUniformRankAtMost(int maxCards) {
		if (cards.isEmpty() || cards.size() > maxCards) {
			return false;
		}
		var rank = cards.get(0).getRank();
		return cards.stream().allMatch(card -> card.getRank() == rank);
	}

	public boolean contains(Card card) {
		return cards.contains(card);
	}

	/** Removes each card once; fails if any card is missing. */
	public Hand without(List<Card> toRemove) {
		if (toRemove == null || toRemove.isEmpty()) {
			throw new ValidationException("Cards to remove are required");
		}
		List<Card> remaining = new java.util.ArrayList<>(cards);
		for (Card card : toRemove) {
			if (!remaining.remove(card)) {
				throw new ValidationException("Card is not in hand: " + card);
			}
		}
		return new Hand(remaining);
	}

	/** Appends cards (e.g. taking a challenged pile). */
	public Hand plus(List<Card> toAdd) {
		if (toAdd == null || toAdd.isEmpty()) {
			return this;
		}
		List<Card> next = new java.util.ArrayList<>(cards);
		next.addAll(toAdd);
		return new Hand(next);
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
