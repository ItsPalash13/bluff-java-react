package com.palashvishwas.games.spring_bluff.game.application.command;

import java.util.List;

import com.palashvishwas.games.spring_bluff.cards.domain.model.Card;
import com.palashvishwas.games.spring_bluff.cards.domain.model.Rank;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;

public record PlayCardsCommand(String roomCode, Actor actor, List<Card> cards, Rank declaredRank) {
}
