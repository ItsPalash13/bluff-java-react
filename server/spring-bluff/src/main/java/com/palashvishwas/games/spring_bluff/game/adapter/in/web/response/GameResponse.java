package com.palashvishwas.games.spring_bluff.game.adapter.in.web.response;

import java.util.List;

import com.palashvishwas.games.spring_bluff.game.application.result.GameView;

/** HTTP response for one viewer: public state plus their own hand only. */
public record GameResponse(GameStateResponse game, List<CardResponse> hand) {

	public static GameResponse from(GameView view) {
		return new GameResponse(
				GameStateResponse.from(view.game()),
				view.hand().stream().map(CardResponse::from).toList());
	}
}
