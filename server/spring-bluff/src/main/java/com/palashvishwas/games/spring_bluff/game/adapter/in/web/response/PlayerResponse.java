package com.palashvishwas.games.spring_bluff.game.adapter.in.web.response;

import com.palashvishwas.games.spring_bluff.game.application.result.PlayerSnapshot;

public record PlayerResponse(
		String actorType,
		String actorId,
		String displayName,
		String avatarImageId,
		String status,
		int cardCount) {

	public static PlayerResponse from(PlayerSnapshot player) {
		return new PlayerResponse(
				player.actor().type().name(),
				player.actor().id(),
				player.displayName(),
				player.avatarImageId(),
				player.status().name(),
				player.cardCount());
	}
}
