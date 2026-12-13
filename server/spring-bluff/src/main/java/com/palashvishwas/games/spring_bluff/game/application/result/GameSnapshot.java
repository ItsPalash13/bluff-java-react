package com.palashvishwas.games.spring_bluff.game.application.result;

import java.time.Instant;
import java.util.List;

import com.palashvishwas.games.spring_bluff.cards.domain.model.Rank;
import com.palashvishwas.games.spring_bluff.game.domain.model.Game;
import com.palashvishwas.games.spring_bluff.game.domain.model.GameStatus;
import com.palashvishwas.games.spring_bluff.game.domain.model.RoundStatus;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;

/** Public game state. Safe to broadcast: no hand faces. */
public record GameSnapshot(
		Long id,
		String roomCode,
		GameStatus status,
		long revision,
		int cardsPerPlayer,
		long turnTimeoutSeconds,
		RoundStatus roundStatus,
		Actor lead,
		Actor currentPlayer,
		Rank declaredRank,
		int pileCardCount,
		int lastPlayCardCount,
		Actor lastPlayActor,
		/** Server clock end of the current action window; clients derive countdown from this. */
		Instant actionDeadlineAt,
		List<PlayerSnapshot> players,
		/** Confirmed finish order (earliest first). */
		List<Actor> winners,
		Actor pendingEmptyActor,
		int outOfPlayCount) {

	public static GameSnapshot from(Game game) {
		var round = game.getCurrentRound();
		var last = round.pile().lastPlay();
		int lastPlay = last.map(play -> play.cardCount()).orElse(0);
		Actor lastPlayActor = last.map(play -> play.actor()).orElse(null);
		return new GameSnapshot(
				game.getId(),
				game.getRoomCode(),
				game.getStatus(),
				game.getRevision(),
				game.getSettings().cardsPerPlayer(),
				game.getSettings().turnTimeout().toSeconds(),
				round.status(),
				round.lead(),
				round.currentPlayer(),
				round.declaredRank(),
				round.pile().cardCount(),
				lastPlay,
				lastPlayActor,
				round.actionDeadlineAt(),
				game.getPlayers().stream().map(PlayerSnapshot::from).toList(),
				game.getWinners(),
				game.pendingEmptyActor(),
				game.getOutOfPlay().size());
	}
}
