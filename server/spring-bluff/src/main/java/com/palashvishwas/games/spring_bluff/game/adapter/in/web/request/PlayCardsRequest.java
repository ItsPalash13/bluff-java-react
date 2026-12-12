package com.palashvishwas.games.spring_bluff.game.adapter.in.web.request;

import java.util.List;

public record PlayCardsRequest(List<CardRef> cards, String declaredRank) {

	public record CardRef(String rank, String suit) {
	}
}
