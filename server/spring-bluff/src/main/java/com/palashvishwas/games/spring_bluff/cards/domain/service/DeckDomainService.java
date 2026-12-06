package com.palashvishwas.games.spring_bluff.cards.domain.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Random;

import com.palashvishwas.games.spring_bluff.cards.domain.model.Card;
import com.palashvishwas.games.spring_bluff.cards.domain.model.Deck;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

/**
 * Pure deck operations: shuffle, cut, split, deal, draw, and combine.
 * Stateless; always returns new {@link Deck} instances.
 */
public class DeckDomainService {

	/**
	 * Fisher–Yates shuffle. Does not mutate the input deck.
	 */
	public Deck shuffle(Deck deck, Random random) {
		requireDeck(deck);
		requireRandom(random);

		List<Card> cards = deck.asMutableList();
		Collections.shuffle(cards, random);
		return Deck.of(cards);
	}

	/**
	 * Cuts the deck at {@code cutIndex}: cards from {@code cutIndex} to the end
	 * move to the top; cards before {@code cutIndex} move to the bottom.
	 *
	 * @param cutIndex index of the first card that becomes the new top (0 keeps order)
	 */
	public Deck cut(Deck deck, int cutIndex) {
		requireDeck(deck);
		if (cutIndex < 0 || cutIndex > deck.size()) {
			throw new ValidationException("Cut index out of range: " + cutIndex);
		}
		if (cutIndex == 0 || cutIndex == deck.size() || deck.size() <= 1) {
			return deck;
		}

		List<Card> cards = deck.cards();
		List<Card> cut = new ArrayList<>(cards.size());
		cut.addAll(cards.subList(cutIndex, cards.size()));
		cut.addAll(cards.subList(0, cutIndex));
		return Deck.of(cut);
	}

	/**
	 * Splits the deck into two piles at {@code splitIndex}.
	 * Left pile is cards {@code [0, splitIndex)}; right pile is {@code [splitIndex, size)}.
	 */
	public SplitResult split(Deck deck, int splitIndex) {
		requireDeck(deck);
		if (splitIndex < 0 || splitIndex > deck.size()) {
			throw new ValidationException("Split index out of range: " + splitIndex);
		}

		List<Card> cards = deck.cards();
		Deck left = Deck.of(cards.subList(0, splitIndex));
		Deck right = Deck.of(cards.subList(splitIndex, cards.size()));
		return new SplitResult(left, right);
	}

	/**
	 * Splits the deck into {@code pileCount} piles by dealing round-robin from the top.
	 * Earlier piles may receive one extra card when the size does not divide evenly.
	 */
	public List<Deck> splitInto(Deck deck, int pileCount) {
		requireDeck(deck);
		if (pileCount <= 0) {
			throw new ValidationException("Pile count must be positive");
		}

		List<List<Card>> piles = new ArrayList<>(pileCount);
		for (int i = 0; i < pileCount; i++) {
			piles.add(new ArrayList<>());
		}

		List<Card> cards = deck.cards();
		for (int i = 0; i < cards.size(); i++) {
			piles.get(i % pileCount).add(cards.get(i));
		}

		List<Deck> result = new ArrayList<>(pileCount);
		for (List<Card> pile : piles) {
			result.add(Deck.of(pile));
		}
		return List.copyOf(result);
	}

	/**
	 * Deals all cards round-robin into {@code handCount} hands from the top of the deck.
	 * Same distribution as {@link #splitInto(Deck, int)}; named for dealing to players.
	 */
	public List<Deck> deal(Deck deck, int handCount) {
		return splitInto(deck, handCount);
	}

	/**
	 * Deals up to {@code cardsPerHand} cards to each of {@code handCount} hands,
	 * round-robin from the top. Remaining undealt cards are returned separately.
	 */
	public DealResult deal(Deck deck, int handCount, int cardsPerHand) {
		requireDeck(deck);
		if (handCount <= 0) {
			throw new ValidationException("Hand count must be positive");
		}
		if (cardsPerHand < 0) {
			throw new ValidationException("Cards per hand cannot be negative");
		}

		int totalToDeal = Math.min(deck.size(), handCount * cardsPerHand);
		List<List<Card>> hands = new ArrayList<>(handCount);
		for (int i = 0; i < handCount; i++) {
			hands.add(new ArrayList<>());
		}

		List<Card> cards = deck.cards();
		for (int i = 0; i < totalToDeal; i++) {
			hands.get(i % handCount).add(cards.get(i));
		}

		List<Deck> dealtHands = new ArrayList<>(handCount);
		for (List<Card> hand : hands) {
			dealtHands.add(Deck.of(hand));
		}

		Deck remaining = Deck.of(cards.subList(totalToDeal, cards.size()));
		return new DealResult(List.copyOf(dealtHands), remaining);
	}

	/**
	 * Draws {@code count} cards from the top. Returns drawn cards and the remaining deck.
	 */
	public DrawResult draw(Deck deck, int count) {
		requireDeck(deck);
		if (count < 0) {
			throw new ValidationException("Draw count cannot be negative");
		}
		if (count > deck.size()) {
			throw new ValidationException("Cannot draw " + count + " cards from a deck of " + deck.size());
		}

		List<Card> cards = deck.cards();
		Deck drawn = Deck.of(cards.subList(0, count));
		Deck remaining = Deck.of(cards.subList(count, cards.size()));
		return new DrawResult(drawn, remaining);
	}

	/**
	 * Draws a single card from the top.
	 */
	public DrawOneResult drawOne(Deck deck) {
		DrawResult result = draw(deck, 1);
		return new DrawOneResult(result.drawn().peekTop(), result.remaining());
	}

	/**
	 * Places {@code cards} on top of {@code deck} (first card in the list becomes the new top).
	 */
	public Deck placeOnTop(Deck deck, List<Card> cards) {
		requireDeck(deck);
		requireCards(cards);

		List<Card> combined = new ArrayList<>(cards.size() + deck.size());
		combined.addAll(cards);
		combined.addAll(deck.cards());
		return Deck.of(combined);
	}

	/**
	 * Places {@code cards} on the bottom of {@code deck}.
	 */
	public Deck placeOnBottom(Deck deck, List<Card> cards) {
		requireDeck(deck);
		requireCards(cards);

		List<Card> combined = new ArrayList<>(deck.size() + cards.size());
		combined.addAll(deck.cards());
		combined.addAll(cards);
		return Deck.of(combined);
	}

	/**
	 * Concatenates decks in order: the first deck's cards are on top.
	 */
	public Deck combine(Deck... decks) {
		if (decks == null || decks.length == 0) {
			throw new ValidationException("At least one deck is required");
		}

		List<Card> combined = new ArrayList<>();
		for (Deck deck : decks) {
			requireDeck(deck);
			combined.addAll(deck.cards());
		}
		return Deck.of(combined);
	}

	/**
	 * Concatenates a list of decks in order: the first deck's cards are on top.
	 */
	public Deck combine(List<Deck> decks) {
		if (decks == null || decks.isEmpty()) {
			throw new ValidationException("At least one deck is required");
		}
		return combine(decks.toArray(Deck[]::new));
	}

	private static void requireDeck(Deck deck) {
		if (deck == null) {
			throw new ValidationException("Deck is required");
		}
	}

	private static void requireRandom(Random random) {
		if (random == null) {
			throw new ValidationException("Random source is required");
		}
	}

	private static void requireCards(List<Card> cards) {
		if (cards == null) {
			throw new ValidationException("Cards are required");
		}
		if (cards.stream().anyMatch(Objects::isNull)) {
			throw new ValidationException("Cards cannot contain null");
		}
	}

	public record SplitResult(Deck left, Deck right) {
	}

	public record DealResult(List<Deck> hands, Deck remaining) {
	}

	public record DrawResult(Deck drawn, Deck remaining) {
	}

	public record DrawOneResult(Card card, Deck remaining) {
	}
}
