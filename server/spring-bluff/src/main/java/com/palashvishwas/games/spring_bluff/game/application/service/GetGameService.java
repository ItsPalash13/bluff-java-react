package com.palashvishwas.games.spring_bluff.game.application.service;

import org.springframework.stereotype.Service;

import com.palashvishwas.games.spring_bluff.game.application.port.in.GetGameUseCase;
import com.palashvishwas.games.spring_bluff.game.application.port.out.GameRepository;
import com.palashvishwas.games.spring_bluff.game.application.result.GameView;
import com.palashvishwas.games.spring_bluff.game.domain.model.Game;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.ForbiddenException;
import com.palashvishwas.games.spring_bluff.platform.exception.NotFoundException;
import com.palashvishwas.games.spring_bluff.room.application.port.in.RoomMembershipQuery;

@Service
public class GetGameService implements GetGameUseCase {

	private final GameRepository gameRepository;
	private final RoomMembershipQuery membershipQuery;

	public GetGameService(GameRepository gameRepository, RoomMembershipQuery membershipQuery) {
		this.gameRepository = gameRepository;
		this.membershipQuery = membershipQuery;
	}

	@Override
	public GameView getForMember(String roomCode, Actor actor) {
		Game game = gameRepository.findByRoomCode(roomCode)
				.orElseThrow(() -> new NotFoundException("No game in this room"));
		if (membershipQuery.roleInRoom(actor, game.getRoomId()).isEmpty()) {
			throw new ForbiddenException("Not a member of this room");
		}
		return GameView.of(game, actor);
	}
}
