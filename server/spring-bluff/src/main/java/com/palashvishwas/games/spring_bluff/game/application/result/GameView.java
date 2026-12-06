package com.palashvishwas.games.spring_bluff.game.application.result;

import java.util.List;

import com.palashvishwas.games.spring_bluff.cards.domain.model.Card;
import com.palashvishwas.games.spring_bluff.game.domain.model.Game;
import com.palashvishwas.games.spring_bluff.game.domain.model.Player;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;

/** Public state plus the viewer's own hand. Empty hand for spectators. */
public record GameView(GameSnapshot game, List<Card> hand) {

	public static GameView of(Game game, Actor viewer) {
		List<Card> hand = game.findPlayer(viewer)
				.map(Player::hand)
				.map(h -> h.cards())
				.orElse(List.of());
		return new GameView(GameSnapshot.from(game), hand);
	}
}
