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
import com.palashvishwas.games.spring_bluff.platform.exception.ConflictException;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

final class NewRoundState implements RoundState {

	static final NewRoundState INSTANCE = new NewRoundState();

	private NewRoundState() {
	}

	@Override
	public RoundStatus status() {
		return RoundStatus.NEW_ROUND;
	}

	@Override
	public boolean isNewRound() {
		return true;
	}

	@Override
	public boolean isInProgress() {
		return false;
	}

	@Override
	public Round withLead(Round round, Actor newLead) {
		if (newLead == null) {
			throw new ValidationException("Lead is required");
		}
		if (newLead.equals(round.lead()) && newLead.equals(round.currentPlayer())) {
			return round;
		}
		return Round.newRound(newLead, round.actionDeadlineAt());
	}

	@Override
	public void assertCanPlay(Round round, Actor actor, Rank declaredRank) {
		if (!actor.equals(round.currentPlayer())) {
			throw new ConflictException("Not your turn");
		}
		if (!actor.equals(round.lead())) {
			throw new ConflictException("Only the lead can open the round");
		}
		if (declaredRank == null) {
			throw new ValidationException("Declared rank is required to open the round");
		}
	}

	@Override
	public Round afterPlay(Round round, Play play, Rank declaredRank, Actor nextPlayer) {
		return round.toInProgress(declaredRank, round.pile().push(play), nextPlayer);
	}

	@Override
	public Round afterPass(
			Round round,
			Actor actor,
			List<Actor> seatOrder,
			Duration turnTimeout,
			Instant now) {
		throw new ConflictException("Cannot pass before the round is opened");
	}

	@Override
	public Round handleTimeout(
			Round round,
			List<Actor> onlineInSeatOrder,
			PlayStack leadHistory,
			Duration turnTimeout,
			Instant now,
			Random random) {
		Actor nextLead = round.chooseNextLeadExcluding(onlineInSeatOrder, round.lead(), leadHistory, random);
		if (nextLead == null) {
			return round;
		}
		return Round.newRound(nextLead, now.plus(turnTimeout));
	}

	@Override
	public Round afterPlayerLeft(
			Round round,
			Actor removed,
			List<Actor> seatOrderBeforeRemoval,
			List<Actor> remainingSeatOrder,
			List<Actor> onlineAmongRemaining,
			PlayStack leadHistory,
			Duration turnTimeout,
			Instant now,
			Random random) {
		if (!removed.equals(round.lead())) {
			return round;
		}
		List<Actor> pool = (onlineAmongRemaining != null && !onlineAmongRemaining.isEmpty())
				? onlineAmongRemaining
				: remainingSeatOrder;
		Actor nextLead = round.chooseNextLeadExcluding(pool, removed, leadHistory, random);
		if (nextLead == null && remainingSeatOrder != null && !remainingSeatOrder.isEmpty()) {
			nextLead = remainingSeatOrder.get(0);
		}
		if (nextLead == null) {
			return round;
		}
		return Round.newRound(nextLead, round.actionDeadlineAt());
	}

	@Override
	public ChallengeResolution resolveChallenge(Round round, Actor challenger) {
		throw new ConflictException("Cannot challenge before the round is opened");
	}
}
