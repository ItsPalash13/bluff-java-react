package com.palashvishwas.games.spring_bluff.game.domain.model;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

/** A seat in a game: who is playing, their connection status and their hand. */
public record Player(Actor actor, String displayName, PlayerStatus status, Hand hand) {

	public Player {
		if (actor == null || status == null || hand == null) {
			throw new ValidationException("Actor, status and hand are required");
		}
	}

	public Player withStatus(PlayerStatus newStatus) {
		if (newStatus == status) {
			return this;
		}
		return new Player(actor, displayName, newStatus, hand);
	}

	public Player withHand(Hand newHand) {
		if (newHand == null) {
			throw new ValidationException("Hand is required");
		}
		if (newHand.equals(hand)) {
			return this;
		}
		return new Player(actor, displayName, status, newHand);
	}
}
