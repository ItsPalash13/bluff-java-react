package com.palashvishwas.games.spring_bluff.game.domain.model;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;

/**
 * Ordered plays: index 0 = bottom (oldest), last = top (newest).
 * Immutable. Used for the live pile and for {@code lastResolvedPlays} lead succession.
 */
public final class PlayStack {

	private final List<Play> plays;

	private PlayStack(List<Play> plays) {
		this.plays = List.copyOf(plays);
	}

	public static PlayStack empty() {
		return new PlayStack(List.of());
	}

	public static PlayStack of(List<Play> plays) {
		return new PlayStack(plays == null ? List.of() : plays);
	}

	public PlayStack push(Play play) {
		List<Play> next = new ArrayList<>(plays);
		next.add(play);
		return new PlayStack(next);
	}

	public List<Play> plays() {
		return plays;
	}

	public boolean isEmpty() {
		return plays.isEmpty();
	}

	public int playCount() {
		return plays.size();
	}

	public int cardCount() {
		return plays.stream().mapToInt(Play::cardCount).sum();
	}

	public Optional<Play> lastPlay() {
		if (plays.isEmpty()) {
			return Optional.empty();
		}
		return Optional.of(plays.get(plays.size() - 1));
	}

	/**
	 * Walks newest → oldest; returns the first actor still in {@code eligible}.
	 */
	public Optional<Actor> nextEligibleLead(List<Actor> eligible) {
		Set<Actor> set = new HashSet<>(eligible);
		for (int i = plays.size() - 1; i >= 0; i--) {
			Actor actor = plays.get(i).actor();
			if (set.contains(actor)) {
				return Optional.of(actor);
			}
		}
		return Optional.empty();
	}
}
