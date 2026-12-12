package com.palashvishwas.games.spring_bluff.game.adapter.out;

import org.springframework.stereotype.Component;

import com.palashvishwas.games.spring_bluff.game.application.port.out.GameRepository;
import com.palashvishwas.games.spring_bluff.room.application.port.out.ActiveGameQuery;

@Component
public class RepositoryActiveGameQuery implements ActiveGameQuery {

	private final GameRepository gameRepository;

	public RepositoryActiveGameQuery(GameRepository gameRepository) {
		this.gameRepository = gameRepository;
	}

	@Override
	public boolean hasInProgressGame(Long roomId) {
		if (roomId == null) {
			return false;
		}
		return gameRepository.hasInProgressGame(roomId);
	}
}
