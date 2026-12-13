package com.palashvishwas.games.spring_bluff.feed.adapter.in.ws;

import java.security.Principal;

import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Controller;

import com.palashvishwas.games.spring_bluff.feed.adapter.in.web.request.FeedItemRequest;
import com.palashvishwas.games.spring_bluff.feed.application.command.PostUserFeedItemCommand;
import com.palashvishwas.games.spring_bluff.feed.application.port.in.PostUserFeedItemUseCase;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.UnauthorizedException;
import com.palashvishwas.games.spring_bluff.room.adapter.in.web.RoomCodeResolver;
import com.palashvishwas.games.spring_bluff.room.adapter.in.ws.RoomSubscriptionInterceptor.ActorPrincipal;

/**
 * STOMP inbound adapter for feed. Client SEND to {@code /app/rooms/{roomCode}/feed}.
 * Same use case as {@link com.palashvishwas.games.spring_bluff.feed.adapter.in.web.FeedController} (HTTP).
 */
@Controller
public class FeedStompController {

	private final PostUserFeedItemUseCase postUserFeedItemUseCase;
	private final RoomCodeResolver roomCodeResolver;

	public FeedStompController(
			PostUserFeedItemUseCase postUserFeedItemUseCase,
			RoomCodeResolver roomCodeResolver) {
		this.postUserFeedItemUseCase = postUserFeedItemUseCase;
		this.roomCodeResolver = roomCodeResolver;
	}

	@MessageMapping("/rooms/{roomCode}/feed")
	public void send(
			@DestinationVariable String roomCode,
			@Payload FeedItemRequest request,
			Principal principal) {
		Actor actor = requireActor(principal);
		Long roomId = roomCodeResolver.requireRoomId(roomCode);
		String code = roomCode.trim().toLowerCase(java.util.Locale.ROOT);
		String text = request == null ? null : request.getText();
		postUserFeedItemUseCase.send(new PostUserFeedItemCommand(roomId, code, actor, text));
	}

	private static Actor requireActor(Principal principal) {
		if (principal instanceof ActorPrincipal actorPrincipal) {
			return actorPrincipal.actor();
		}
		throw new UnauthorizedException("Not authenticated on WebSocket");
	}
}
