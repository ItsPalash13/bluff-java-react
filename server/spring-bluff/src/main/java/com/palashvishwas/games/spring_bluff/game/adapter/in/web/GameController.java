package com.palashvishwas.games.spring_bluff.game.adapter.in.web;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.palashvishwas.games.spring_bluff.game.adapter.in.web.request.StartGameRequest;
import com.palashvishwas.games.spring_bluff.game.adapter.in.web.response.GameResponse;
import com.palashvishwas.games.spring_bluff.game.application.command.StartGameCommand;
import com.palashvishwas.games.spring_bluff.game.application.port.in.GetGameUseCase;
import com.palashvishwas.games.spring_bluff.game.application.port.in.StartGameUseCase;
import com.palashvishwas.games.spring_bluff.identity.actor.application.port.in.CurrentActor;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;
import com.palashvishwas.games.spring_bluff.room.adapter.in.web.RoomCodeResolver;

/**
 * Game HTTP API, scoped to a room. The response to {@code GET} contains only the caller's own hand.
 */
@RestController
@RequestMapping("/api/rooms/{roomCode}/game")
public class GameController {

	private final StartGameUseCase startGameUseCase;
	private final GetGameUseCase getGameUseCase;
	private final CurrentActor currentActor;
	private final RoomCodeResolver roomCodeResolver;

	public GameController(
			StartGameUseCase startGameUseCase,
			GetGameUseCase getGameUseCase,
			CurrentActor currentActor,
			RoomCodeResolver roomCodeResolver) {
		this.startGameUseCase = startGameUseCase;
		this.getGameUseCase = getGameUseCase;
		this.currentActor = currentActor;
		this.roomCodeResolver = roomCodeResolver;
	}

	@PostMapping("/start")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("@roomSecurity.canStartGame(#roomCode)")
	public GameResponse start(@PathVariable String roomCode, @RequestBody StartGameRequest request) {
		if (request == null || request.cardsPerPlayer() == null) {
			throw new ValidationException("cardsPerPlayer is required");
		}
		Actor actor = currentActor.requireActor();
		Long roomId = roomCodeResolver.requireRoomId(roomCode);
		return GameResponse.from(
				startGameUseCase.start(new StartGameCommand(roomId, actor, request.cardsPerPlayer())));
	}

	@GetMapping
	@PreAuthorize("@roomSecurity.canGetRoom(#roomCode)")
	public GameResponse get(@PathVariable String roomCode) {
		Actor actor = currentActor.requireActor();
		return GameResponse.from(getGameUseCase.getForMember(roomCode.trim().toUpperCase(), actor));
	}
}
