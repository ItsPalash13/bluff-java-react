package com.palashvishwas.games.spring_bluff.game.domain.model;

import java.time.Duration;

import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;

/**
 * Admin-chosen game configuration. One standard 52-card deck is always used.
 * <p>
 * {@code cardsPerPlayer} must lie in
 * {@code [MIN_CARDS_PER_PLAYER, DECK_SIZE / playerCount]}. Undealt cards stay out of play.
 * {@code turnTimeout} is the lead-open / turn window used for server deadlines.
 */
public record GameSettings(int cardsPerPlayer, Duration turnTimeout) {

	public static final int MIN_PLAYERS = 2;
	public static final int MAX_PLAYERS = Room.MAX_PLAYERS;
	public static final int MIN_CARDS_PER_PLAYER = 5;
	public static final int DECK_SIZE = 52;
	public static final Duration DEFAULT_TURN_TIMEOUT = Duration.ofSeconds(30);

	public GameSettings {
		if (cardsPerPlayer < MIN_CARDS_PER_PLAYER) {
			throw new ValidationException("Cards per player must be at least " + MIN_CARDS_PER_PLAYER);
		}
		if (turnTimeout == null || turnTimeout.isNegative() || turnTimeout.isZero()) {
			throw new ValidationException("Turn timeout must be positive");
		}
	}

	public static GameSettings of(int cardsPerPlayer) {
		return new GameSettings(cardsPerPlayer, DEFAULT_TURN_TIMEOUT);
	}

	public static GameSettings of(int cardsPerPlayer, Duration turnTimeout) {
		return new GameSettings(cardsPerPlayer, turnTimeout);
	}

	/** Upper bound for a given player count (what the admin UI may offer). */
	public static int maxCardsPerPlayer(int playerCount) {
		if (playerCount < MIN_PLAYERS || playerCount > MAX_PLAYERS) {
			throw new ValidationException(
					"Game needs " + MIN_PLAYERS + " to " + MAX_PLAYERS + " players");
		}
		return DECK_SIZE / playerCount;
	}

	/** Start-time check against the real player count. */
	public void requireValidFor(int playerCount) {
		int max = maxCardsPerPlayer(playerCount);
		if (cardsPerPlayer > max) {
			throw new ValidationException(
					"With " + playerCount + " players, cards per player must be at most " + max);
		}
	}

	public int totalCardsInPlay(int playerCount) {
		return cardsPerPlayer * playerCount;
	}
}
