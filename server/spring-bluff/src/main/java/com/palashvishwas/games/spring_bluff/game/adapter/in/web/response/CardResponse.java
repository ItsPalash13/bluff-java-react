package com.palashvishwas.games.spring_bluff.game.adapter.in.web.response;

import com.palashvishwas.games.spring_bluff.cards.domain.model.Card;

public record CardResponse(String rank, String suit) {

	public static CardResponse from(Card card) {
		return new CardResponse(card.getRank().name(), card.getSuit().name());
	}
}
