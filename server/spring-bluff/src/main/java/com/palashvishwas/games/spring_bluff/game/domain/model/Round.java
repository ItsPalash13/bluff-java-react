package com.palashvishwas.games.spring_bluff.game.domain.model;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

/**
 * Current round. For now only the opening state exists: a new round and the lead
 * (the player who opens it). Plays, pile and challenges come with the game logic.
 */
public record Round(RoundStatus status, Actor lead) {

	public Round {
		if (status == null || lead == null) {
			throw new ValidationException("Round status and lead are required");
		}
	}

	public static Round newRound(Actor lead) {
		return new Round(RoundStatus.NEW_ROUND, lead);
	}

	public Round withLead(Actor newLead) {
		return new Round(status, newLead);
	}
}
