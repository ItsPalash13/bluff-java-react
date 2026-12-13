package com.palashvishwas.games.spring_bluff.feed.adapter.in.web;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.palashvishwas.games.spring_bluff.feed.adapter.in.web.request.FeedItemRequest;
import com.palashvishwas.games.spring_bluff.feed.adapter.in.web.response.FeedItemResponse;
import com.palashvishwas.games.spring_bluff.feed.application.command.PostUserFeedItemCommand;
import com.palashvishwas.games.spring_bluff.feed.application.port.in.PostUserFeedItemUseCase;
import com.palashvishwas.games.spring_bluff.identity.actor.application.port.in.CurrentActor;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.room.adapter.in.web.RoomCodeResolver;

/**
 * HTTP inbound adapter for feed (kept alongside {@code FeedStompController} to show
 * multiple adapters over the same {@link PostUserFeedItemUseCase}).
 * Preferred client path is STOMP SEND {@code /app/rooms/{roomCode}/feed}.
 */
@RestController
@RequestMapping("/api/rooms/{roomCode}/feed")
public class FeedController {

	private final PostUserFeedItemUseCase postUserFeedItemUseCase;
	private final CurrentActor currentActor;
	private final RoomCodeResolver roomCodeResolver;

	public FeedController(
			PostUserFeedItemUseCase postUserFeedItemUseCase,
			CurrentActor currentActor,
			RoomCodeResolver roomCodeResolver) {
		this.postUserFeedItemUseCase = postUserFeedItemUseCase;
		this.currentActor = currentActor;
		this.roomCodeResolver = roomCodeResolver;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("@roomSecurity.canPostFeed(#roomCode)")
	public FeedItemResponse post(
			@PathVariable String roomCode,
			@RequestBody FeedItemRequest request) {
		Actor actor = currentActor.requireActor();
		Long roomId = roomCodeResolver.requireRoomId(roomCode);
		String code = roomCode.trim().toLowerCase(java.util.Locale.ROOT);
		String text = request == null ? null : request.getText();
		return FeedItemResponse.from(
				postUserFeedItemUseCase.send(new PostUserFeedItemCommand(roomId, code, actor, text)));
	}
}
