package com.palashvishwas.games.spring_bluff.game.domain.model;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

/**
 * Picks the next lead: walk {@code lastResolvedPlays} newest→oldest among eligible,
 * else next seat after {@code after}, else random among eligible.
 */
public final class LeadSuccession {

	private LeadSuccession() {
	}

	public static Actor choose(
			PlayStack history,
			List<Actor> seatOrder,
			Actor after,
			List<Actor> eligible,
			Random random) {
		if (eligible == null || eligible.isEmpty()) {
			throw new ValidationException("At least one eligible lead is required");
		}
		if (history != null) {
			var fromPile = history.nextEligibleLead(eligible);
			if (fromPile.isPresent()) {
				return fromPile.get();
			}
		}
		Actor seatNext = nextEligibleSeat(seatOrder, after, eligible);
		if (seatNext != null) {
			return seatNext;
		}
		if (random == null) {
			throw new ValidationException("Random source is required");
		}
		return eligible.get(random.nextInt(eligible.size()));
	}

	/** Next actor after {@code after} in seat order that appears in {@code eligible}. */
	public static Actor nextEligibleSeat(List<Actor> seatOrder, Actor after, List<Actor> eligible) {
		if (seatOrder == null || seatOrder.isEmpty() || after == null) {
			return null;
		}
		Set<Actor> set = new HashSet<>(eligible);
		int index = seatOrder.indexOf(after);
		if (index < 0) {
			return null;
		}
		for (int step = 1; step <= seatOrder.size(); step++) {
			Actor candidate = seatOrder.get((index + step) % seatOrder.size());
			if (set.contains(candidate)) {
				return candidate;
			}
		}
		return null;
	}

	/**
	 * Next remaining actor after {@code removed} using pre-removal seat order.
	 */
	public static Actor nextAfterRemoval(List<Actor> beforeRemoval, Actor removed, List<Actor> remaining) {
		if (remaining == null || remaining.isEmpty()) {
			return null;
		}
		return nextEligibleSeat(beforeRemoval, removed, remaining);
	}
}
