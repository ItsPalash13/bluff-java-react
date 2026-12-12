package com.palashvishwas.games.spring_bluff.game.domain.model;

import java.time.Instant;
import java.util.List;

import com.palashvishwas.games.spring_bluff.cards.domain.model.Card;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

/** One face-down placement onto the pile. */
public record Play(Actor actor, List<Card> cards, Instant at) {

	public static final int MIN_CARDS = 1;
	public static final int MAX_CARDS = 4;

	public Play {
		if (actor == null || at == null) {
			throw new ValidationException("Play actor and time are required");
		}
		if (cards == null || cards.size() < MIN_CARDS || cards.size() > MAX_CARDS) {
			throw new ValidationException(
					"Play must contain between " + MIN_CARDS + " and " + MAX_CARDS + " cards");
		}
		cards = List.copyOf(cards);
	}

	public int cardCount() {
		return cards.size();
	}
}
