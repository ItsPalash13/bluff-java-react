package com.palashvishwas.games.spring_bluff.game.domain.model.states.round;

import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import com.palashvishwas.games.spring_bluff.cards.domain.model.Rank;
import com.palashvishwas.games.spring_bluff.game.domain.model.ChallengeResolution;
import com.palashvishwas.games.spring_bluff.game.domain.model.LeadSuccession;
import com.palashvishwas.games.spring_bluff.game.domain.model.Play;
import com.palashvishwas.games.spring_bluff.game.domain.model.PlayStack;
import com.palashvishwas.games.spring_bluff.game.domain.model.Round;
import com.palashvishwas.games.spring_bluff.game.domain.model.RoundStatus;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.ConflictException;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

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

	@Override
	public Round afterPass(
			Round round,
			Actor actor,
			List<Actor> seatOrder,
			Duration turnTimeout,
			Instant now) {
		if (actor == null || now == null) {
			throw new ValidationException("Actor and time are required");
		}
		if (!actor.equals(round.currentPlayer())) {
			throw new ConflictException("Not your turn");
		}
		if (round.pile().isEmpty()) {
			throw new ConflictException("Nothing to pass on");
		}
		if (seatOrder == null || seatOrder.isEmpty()) {
			throw new ValidationException("Seat order is required");
		}
		if (turnTimeout == null) {
			throw new ValidationException("Turn timeout is required");
		}

		Set<Actor> passed = Round.withPasser(round.passedSinceLastPlay(), actor);
		if (Round.everyonePassed(passed, seatOrder)) {
			return flush(round, seatOrder, turnTimeout, now);
		}

		Actor next = LeadSuccession.nextEligibleSeat(seatOrder, actor, seatOrder);
		if (next == null) {
			return round;
		}
		return round.withCurrentPlayerAndPassed(next, passed).withActionDeadline(now.plus(turnTimeout));
	}

	@Override
	public Round handleTimeout(
			Round round,
			List<Actor> onlineInSeatOrder,
			PlayStack leadHistory,
			Duration turnTimeout,
			Instant now,
			Random random) {
		List<Actor> seats = (onlineInSeatOrder != null && !onlineInSeatOrder.isEmpty())
				? onlineInSeatOrder
				: List.of(round.currentPlayer());
		return afterPass(round, round.currentPlayer(), seats, turnTimeout, now);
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
		if (remainingSeatOrder == null || remainingSeatOrder.isEmpty()) {
			return round;
		}
		if (turnTimeout == null || now == null) {
			throw new ValidationException("Turn timeout and time are required");
		}

		// Current leave = auto-pass among who remains.
		if (removed.equals(round.currentPlayer())) {
			Set<Actor> passed = Round.withPasser(round.passedSinceLastPlay(), removed);
			Set<Actor> passedAmongRemaining = without(passed, removed);
			if (Round.everyonePassed(passedAmongRemaining, remainingSeatOrder)) {
				return flush(round, remainingSeatOrder, turnTimeout, now);
			}
			Actor next = LeadSuccession.nextAfterRemoval(
					seatOrderBeforeRemoval, removed, remainingSeatOrder);
			if (next == null) {
				next = remainingSeatOrder.get(0);
			}
			return round
					.withCurrentPlayerAndPassed(next, passedAmongRemaining)
					.withActionDeadline(now.plus(turnTimeout));
		}

		// Turn already crossed them / they are waiting: drop from the pass set; maybe flush.
		Set<Actor> passedAmongRemaining = without(round.passedSinceLastPlay(), removed);
		if (Round.everyonePassed(passedAmongRemaining, remainingSeatOrder)) {
			return flush(round, remainingSeatOrder, turnTimeout, now);
		}
		return round.withPassedSinceLastPlay(passedAmongRemaining);
	}

	private static Round flush(Round round, List<Actor> seatOrder, Duration turnTimeout, Instant now) {
		Actor lastPlayer = round.pile().lastPlay().map(Play::actor).orElse(null);
		Actor newLead;
		if (lastPlayer != null && seatOrder.contains(lastPlayer)) {
			newLead = lastPlayer;
		} else {
			newLead = seatOrder.get(0);
		}
		return Round.newRound(newLead, now.plus(turnTimeout));
	}

	@Override
	public ChallengeResolution resolveChallenge(Round round, Actor challenger) {
		if (challenger == null) {
			throw new ValidationException("Challenger is required");
		}
		if (round.pile().isEmpty()) {
			throw new ConflictException("Nothing to challenge");
		}
		Play last = round.pile().lastPlay().orElseThrow(() -> new ConflictException("Nothing to challenge"));
		Actor lastPlayer = last.actor();
		if (challenger.equals(lastPlayer)) {
			throw new ConflictException("Cannot challenge your own play");
		}
		Rank claimed = round.declaredRank();
		if (claimed == null) {
			throw new ConflictException("No declared rank to challenge");
		}
		boolean honest = last.cards().stream().allMatch(card -> card.getRank() == claimed);
		boolean bluffCaught = !honest;
		Actor pileReceiver = bluffCaught ? lastPlayer : challenger;
		Actor newLead = bluffCaught ? challenger : lastPlayer;
		return new ChallengeResolution(bluffCaught, challenger, lastPlayer, pileReceiver, newLead, round.pile());
	}

	private static Set<Actor> without(Set<Actor> passed, Actor removed) {
		Set<Actor> next = new HashSet<>(passed == null ? Set.of() : passed);
		next.remove(removed);
		return Set.copyOf(next);
	}
}
