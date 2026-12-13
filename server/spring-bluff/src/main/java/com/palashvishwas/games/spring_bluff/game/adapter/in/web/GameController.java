package com.palashvishwas.games.spring_bluff.game.adapter.in.web;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.palashvishwas.games.spring_bluff.cards.domain.model.Card;
import com.palashvishwas.games.spring_bluff.cards.domain.model.Rank;
import com.palashvishwas.games.spring_bluff.cards.domain.model.Suit;
import com.palashvishwas.games.spring_bluff.game.adapter.in.web.request.PlayCardsRequest;
import com.palashvishwas.games.spring_bluff.game.adapter.in.web.request.StartGameRequest;
import com.palashvishwas.games.spring_bluff.game.adapter.in.web.response.GameResponse;
import com.palashvishwas.games.spring_bluff.game.application.command.ChallengeCommand;
import com.palashvishwas.games.spring_bluff.game.application.command.PassTurnCommand;
import com.palashvishwas.games.spring_bluff.game.application.command.PlayCardsCommand;
import com.palashvishwas.games.spring_bluff.game.application.command.StartGameCommand;
import com.palashvishwas.games.spring_bluff.game.application.port.in.ChallengeUseCase;
import com.palashvishwas.games.spring_bluff.game.application.port.in.GetGameUseCase;
import com.palashvishwas.games.spring_bluff.game.application.port.in.PassTurnUseCase;
import com.palashvishwas.games.spring_bluff.game.application.port.in.PlayCardsUseCase;
import com.palashvishwas.games.spring_bluff.game.application.port.in.StartGameUseCase;
import com.palashvishwas.games.spring_bluff.identity.actor.application.port.in.CurrentActor;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;
import com.palashvishwas.games.spring_bluff.room.adapter.in.web.RoomCodeResolver;

/**
 * Game HTTP API, scoped to a room.
 * Responses for {@code GET}, {@code play}, {@code pass}, and {@code challenge} include only the caller's hand.
 */
@RestController
@RequestMapping("/api/rooms/{roomCode}/game")
public class GameController {

	private final StartGameUseCase startGameUseCase;
	private final PlayCardsUseCase playCardsUseCase;
	private final PassTurnUseCase passTurnUseCase;
	private final ChallengeUseCase challengeUseCase;
	private final GetGameUseCase getGameUseCase;
	private final CurrentActor currentActor;
	private final RoomCodeResolver roomCodeResolver;

	public GameController(
			StartGameUseCase startGameUseCase,
			PlayCardsUseCase playCardsUseCase,
			PassTurnUseCase passTurnUseCase,
			ChallengeUseCase challengeUseCase,
			GetGameUseCase getGameUseCase,
			CurrentActor currentActor,
			RoomCodeResolver roomCodeResolver) {
		this.startGameUseCase = startGameUseCase;
		this.playCardsUseCase = playCardsUseCase;
		this.passTurnUseCase = passTurnUseCase;
		this.challengeUseCase = challengeUseCase;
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

	@PostMapping("/play")
	@PreAuthorize("@roomSecurity.canGetRoom(#roomCode)")
	public GameResponse play(@PathVariable String roomCode, @RequestBody PlayCardsRequest request) {
		if (request == null || request.cards() == null || request.cards().isEmpty()) {
			throw new ValidationException("cards are required");
		}
		Actor actor = currentActor.requireActor();
		List<Card> cards = new ArrayList<>();
		for (PlayCardsRequest.CardRef ref : request.cards()) {
			cards.add(Card.of(parseRank(ref.rank()), parseSuit(ref.suit())));
		}
		Rank declared = request.declaredRank() == null || request.declaredRank().isBlank()
				? null
				: parseRank(request.declaredRank());
		return GameResponse.from(playCardsUseCase.play(
				new PlayCardsCommand(roomCode.trim().toLowerCase(Locale.ROOT), actor, cards, declared)));
	}

	@PostMapping("/pass")
	@PreAuthorize("@roomSecurity.canGetRoom(#roomCode)")
	public GameResponse pass(@PathVariable String roomCode) {
		Actor actor = currentActor.requireActor();
		return GameResponse.from(passTurnUseCase.pass(
				new PassTurnCommand(roomCode.trim().toLowerCase(Locale.ROOT), actor)));
	}

	@PostMapping("/challenge")
	@PreAuthorize("@roomSecurity.canGetRoom(#roomCode)")
	public GameResponse challenge(@PathVariable String roomCode) {
		Actor actor = currentActor.requireActor();
		return GameResponse.from(challengeUseCase.challenge(
				new ChallengeCommand(roomCode.trim().toLowerCase(Locale.ROOT), actor)));
	}

	@GetMapping
	@PreAuthorize("@roomSecurity.canGetRoom(#roomCode)")
	public GameResponse get(@PathVariable String roomCode) {
		Actor actor = currentActor.requireActor();
		return GameResponse.from(getGameUseCase.getForMember(roomCode.trim().toLowerCase(Locale.ROOT), actor));
	}

	private static Rank parseRank(String value) {
		if (value == null || value.isBlank()) {
			throw new ValidationException("Card rank is required");
		}
		try {
			return Rank.valueOf(value.trim().toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException ex) {
			throw new ValidationException("Unknown rank: " + value);
		}
	}

	private static Suit parseSuit(String value) {
		if (value == null || value.isBlank()) {
			throw new ValidationException("Card suit is required");
		}
		try {
			return Suit.valueOf(value.trim().toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException ex) {
			throw new ValidationException("Unknown suit: " + value);
		}
	}
}
