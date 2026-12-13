package com.palashvishwas.games.spring_bluff.game.domain.model;

public enum PlayerStatus {
	ACTIVE,
	/** Socket dropped; inside the room's grace period before removal. */
	DISCONNECTED,
	/** Confirmed winner; no longer takes turns. */
	OUT
}
