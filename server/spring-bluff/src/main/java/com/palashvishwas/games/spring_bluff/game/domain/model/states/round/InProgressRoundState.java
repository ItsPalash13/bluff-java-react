package com.palashvishwas.games.spring_bluff.game.domain.model.states.round;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Random;

import com.palashvishwas.games.spring_bluff.cards.domain.model.Rank;
import com.palashvishwas.games.spring_bluff.game.domain.model.LeadSuccession;
import com.palashvishwas.games.spring_bluff.game.domain.model.Play;
import com.palashvishwas.games.spring_bluff.game.domain.model.PlayStack;
import com.palashvishwas.games.spring_bluff.game.domain.model.Round;
import com.palashvishwas.games.spring_bluff.game.domain.model.RoundStatus;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.ConflictException;

final class InProgressRoundState implements RoundState {

	static final InProgressRoundState INSTANCE = new InProgressRoundState();

	private InProgressRoundState() {
	}

	@Override
	public RoundStatus status() {
		return RoundStatus.IN_PROGRESS;
	}

	@Override
	public boolean isNewRound() {
		return false;
	}

	@Override
	public boolean isInProgress() {
		return true;
	}

	@Override
	public Round withLead(Round round, Actor newLead) {
		throw new ConflictException("Cannot change lead while the round is in progress");
	}

	@Override
	public void assertCanPlay(Round round, Actor actor, Rank declaredRank) {
		if (!actor.equals(round.currentPlayer())) {
			throw new ConflictException("Not your turn");
		}
	}

	@Override
	public Round afterPlay(Round round, Play play, Rank declaredRank, Actor nextPlayer) {
		return round.withPileAndCurrent(round.pile().push(play), nextPlayer);
	}

	/** Turn timeout during an open pile is not implemented yet. */
	@Override
	public Round handleTimeout(
			Round round,
			List<Actor> onlineInSeatOrder,
			PlayStack leadHistory,
			Duration turnTimeout,
			Instant now,
			Random random) {
		return round;
	}

	@Override
	public Round afterPlayerLeft(
			Round round,
			Actor removed,
			List<Actor> seatOrderBeforeRemoval,
			List<Actor> remainingSeatOrder,
			List<Actor> onlineAmongRemaining,
			PlayStack leadHistory,
			Random random) {
		if (!removed.equals(round.currentPlayer())) {
			return round;
		}
		if (remainingSeatOrder == null || remainingSeatOrder.isEmpty()) {
			return round;
		}
		Actor next = LeadSuccession.nextAfterRemoval(seatOrderBeforeRemoval, removed, remainingSeatOrder);
		if (next == null) {
			next = remainingSeatOrder.get(0);
		}
		return round.withCurrentPlayer(next);
	}
}
