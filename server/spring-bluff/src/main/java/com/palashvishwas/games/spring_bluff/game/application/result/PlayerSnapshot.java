package com.palashvishwas.games.spring_bluff.game.application.result;

import com.palashvishwas.games.spring_bluff.game.domain.model.Player;
import com.palashvishwas.games.spring_bluff.game.domain.model.PlayerStatus;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;

/** Public view of a seat: never includes the cards themselves. */
public record PlayerSnapshot(Actor actor, String displayName, PlayerStatus status, int cardCount) {

	public static PlayerSnapshot from(Player player) {
		return new PlayerSnapshot(player.actor(), player.displayName(), player.status(), player.hand().count());
	}
}
