package com.palashvishwas.games.spring_bluff.game.domain.model.states.round;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Random;

import com.palashvishwas.games.spring_bluff.cards.domain.model.Rank;
import com.palashvishwas.games.spring_bluff.game.domain.model.Play;
import com.palashvishwas.games.spring_bluff.game.domain.model.PlayStack;
import com.palashvishwas.games.spring_bluff.game.domain.model.Round;
import com.palashvishwas.games.spring_bluff.game.domain.model.RoundStatus;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;

/**
 * Round phase: {@code NEW_ROUND} (lead opens) or {@code IN_PROGRESS} (plays continue).
 * Play, timeout, and leave succession policy live here. {@code Game} supplies roster context
 * (online / remaining seats, lead history, timeout duration) and applies the returned {@link Round}.
 */
public interface RoundState {

	RoundStatus status();

	boolean isNewRound();

	boolean isInProgress();

	Round withLead(Round round, Actor newLead);

	/** Throws if this actor cannot play in this phase. */
	void assertCanPlay(Round round, Actor actor, Rank declaredRank);

	/** Apply a validated play: update pile / phase / current player. */
	Round afterPlay(Round round, Play play, Rank declaredRank, Actor nextPlayer);

	/**
	 * Fired action deadline. {@code NEW_ROUND}: skip lead; {@code IN_PROGRESS}: turn timeout (later).
	 */
	Round handleTimeout(
			Round round,
			List<Actor> onlineInSeatOrder,
			PlayStack leadHistory,
			Duration turnTimeout,
			Instant now,
			Random random);

	/**
	 * A seated player left. {@code NEW_ROUND}: re-pick lead if lead left;
	 * {@code IN_PROGRESS}: advance current if current left.
	 */
	Round afterPlayerLeft(
			Round round,
			Actor removed,
			List<Actor> seatOrderBeforeRemoval,
			List<Actor> remainingSeatOrder,
			List<Actor> onlineAmongRemaining,
			PlayStack leadHistory,
			Random random);
}
