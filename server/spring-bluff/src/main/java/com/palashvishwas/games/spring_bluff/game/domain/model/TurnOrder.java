package com.palashvishwas.games.spring_bluff.game.domain.model;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

/** Circular seat order from the game's player list. */
public final class TurnOrder {

	private TurnOrder() {
	}

	public static Actor nextAfter(List<Player> seatedInOrder, Actor current) {
		if (seatedInOrder == null || seatedInOrder.isEmpty()) {
			throw new ValidationException("No players seated");
		}
		int index = indexOf(seatedInOrder, current);
		if (index < 0) {
			return seatedInOrder.get(0).actor();
		}
		return seatedInOrder.get((index + 1) % seatedInOrder.size()).actor();
	}

	/**
	 * Next seated actor after {@code removed} in the pre-removal order, among {@code remaining}.
	 */
	public static Actor nextAfterRemoval(List<Player> beforeRemoval, Actor removed, List<Player> remaining) {
		if (remaining == null || remaining.isEmpty()) {
			throw new ValidationException("No players remaining");
		}
		Set<Actor> left = remaining.stream().map(Player::actor).collect(Collectors.toSet());
		int index = indexOf(beforeRemoval, removed);
		if (index < 0) {
			return remaining.get(0).actor();
		}
		for (int step = 1; step <= beforeRemoval.size(); step++) {
			Actor candidate = beforeRemoval.get((index + step) % beforeRemoval.size()).actor();
			if (left.contains(candidate)) {
				return candidate;
			}
		}
		return remaining.get(0).actor();
	}

	private static int indexOf(List<Player> players, Actor actor) {
		for (int i = 0; i < players.size(); i++) {
			if (players.get(i).actor().equals(actor)) {
				return i;
			}
		}
		return -1;
	}
}
