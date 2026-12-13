package com.palashvishwas.games.spring_bluff.game.domain.model;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;

/**
 * Result of challenging the last play.
 * {@code bluffCaught}: last play did not match the declared rank.
 */
public record ChallengeResolution(
		boolean bluffCaught,
		Actor challenger,
		Actor lastPlayer,
		Actor pileReceiver,
		Actor newLead,
		PlayStack pile) {
}
