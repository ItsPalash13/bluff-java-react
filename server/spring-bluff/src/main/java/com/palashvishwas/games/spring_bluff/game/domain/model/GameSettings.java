package com.palashvishwas.games.spring_bluff.game.domain.model;

import java.time.Duration;

import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;
import com.palashvishwas.games.spring_bluff.room.domain.model.Room;

/**
 * Admin-chosen game configuration. One standard 52-card deck is always used.
 * <p>
 * {@code cardsPerPlayer} must be at least {@link #MIN_CARDS_PER_PLAYER} and at most
 * {@code DECK_SIZE / playerCount}. Allowed sizes are the minimum, multiples of
 * {@link #CARDS_PER_PLAYER_STEP}, and the exact table max {@code floor(52 / players)}.
 * Undealt cards stay out of play.
 * {@code turnTimeout} is the lead-open / turn window used for server deadlines.
 */
public record GameSettings(int cardsPerPlayer, Duration turnTimeout) {

	public static final int MIN_PLAYERS = 2;
	public static final int MAX_PLAYERS = Room.MAX_PLAYERS;
	public static final int MIN_CARDS_PER_PLAYER = 7;
	/** Lobby step sizes (13, 26, …) in addition to 7 and floor(52 / players). */
	public static final int CARDS_PER_PLAYER_STEP = 13;
	public static final int DECK_SIZE = 52;
	public static final Duration DEFAULT_TURN_TIMEOUT = Duration.ofSeconds(30);

	public GameSettings {
		if (cardsPerPlayer < MIN_CARDS_PER_PLAYER) {
			throw new ValidationException("Cards per player must be at least " + MIN_CARDS_PER_PLAYER);
		}
		if (cardsPerPlayer > maxCardsPerPlayer(MIN_PLAYERS)) {
			throw new ValidationException(
					"Cards per player must be at most " + maxCardsPerPlayer(MIN_PLAYERS));
		}
		if (turnTimeout == null || turnTimeout.isNegative() || turnTimeout.isZero()) {
			throw new ValidationException("Turn timeout must be positive");
		}
	}

	/** True for 7, multiples of 13 within max, or exactly {@code max}. */
	public static boolean isAllowedHandSize(int cardsPerPlayer, int maxCardsPerPlayer) {
		if (cardsPerPlayer < MIN_CARDS_PER_PLAYER || cardsPerPlayer > maxCardsPerPlayer) {
			return false;
		}
		return cardsPerPlayer == MIN_CARDS_PER_PLAYER
				|| cardsPerPlayer % CARDS_PER_PLAYER_STEP == 0
				|| cardsPerPlayer == maxCardsPerPlayer;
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
		if (!isAllowedHandSize(cardsPerPlayer, max)) {
			throw new ValidationException(
					"With " + playerCount + " players, cards per player must be "
							+ MIN_CARDS_PER_PLAYER + ", a multiple of " + CARDS_PER_PLAYER_STEP
							+ ", or exactly " + max);
		}
	}

	public int totalCardsInPlay(int playerCount) {
		return cardsPerPlayer * playerCount;
	}
}
