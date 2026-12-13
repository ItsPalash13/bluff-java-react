package com.palashvishwas.games.spring_bluff.game.domain.model.states.round;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Random;

import com.palashvishwas.games.spring_bluff.cards.domain.model.Rank;
import com.palashvishwas.games.spring_bluff.game.domain.model.ChallengeResolution;
import com.palashvishwas.games.spring_bluff.game.domain.model.Play;
import com.palashvishwas.games.spring_bluff.game.domain.model.PlayStack;
import com.palashvishwas.games.spring_bluff.game.domain.model.Round;
import com.palashvishwas.games.spring_bluff.game.domain.model.RoundStatus;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;

/**
 * Round phase: {@code NEW_ROUND} (lead opens) or {@code IN_PROGRESS} (play / pass / flush / challenge).
 * {@code Game} applies pile side effects (flush → out of play, challenge → hand).
 */
public interface RoundState {

	RoundStatus status();

	boolean isNewRound();

	boolean isInProgress();

	Round withLead(Round round, Actor newLead);

	/** Throws if this actor cannot play in this phase. */
	void assertCanPlay(Round round, Actor actor, Rank declaredRank);

	/** Apply a validated play: update pile / phase / current player; resets pass circle. */
	Round afterPlay(Round round, Play play, Rank declaredRank, Actor nextPlayer);

	/**
	 * Pass (or auto-pass). Flush when consecutive passes since last play ≥ seated count
	 * (everyone at the table has passed once; a new play resets the circle).
	 */
	Round afterPass(
			Round round,
			Actor actor,
			List<Actor> seatOrder,
			Duration turnTimeout,
			Instant now);

	/**
	 * Fired action deadline. {@code NEW_ROUND}: skip lead; {@code IN_PROGRESS}: auto-pass.
	 */
	Round handleTimeout(
			Round round,
			List<Actor> onlineInSeatOrder,
			PlayStack leadHistory,
			Duration turnTimeout,
			Instant now,
			Random random);

	/**
	 * Seated player left. Current player leave = auto-pass; others are dropped from the circle.
	 * May flush if remaining seated players have all already passed.
	 */
	Round afterPlayerLeft(
			Round round,
			Actor removed,
			List<Actor> seatOrderBeforeRemoval,
			List<Actor> remainingSeatOrder,
			List<Actor> onlineAmongRemaining,
			PlayStack leadHistory,
			Duration turnTimeout,
			Instant now,
			Random random);

	/**
	 * Challenge the last play. Anyone except the last player may challenge in {@code IN_PROGRESS}.
	 * Checks only the last play against the declared rank; {@code Game} moves the whole pile.
	 */
	ChallengeResolution resolveChallenge(Round round, Actor challenger);
}
