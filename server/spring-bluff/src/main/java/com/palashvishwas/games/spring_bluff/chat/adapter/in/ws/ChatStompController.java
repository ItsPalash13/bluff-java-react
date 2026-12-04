package com.palashvishwas.games.spring_bluff.chat.adapter.in.ws;

import java.security.Principal;

import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Controller;

import com.palashvishwas.games.spring_bluff.chat.adapter.in.web.request.ChatMessageRequest;
import com.palashvishwas.games.spring_bluff.chat.application.command.SendChatMessageCommand;
import com.palashvishwas.games.spring_bluff.chat.application.port.in.SendChatMessageUseCase;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.platform.exception.UnauthorizedException;
import com.palashvishwas.games.spring_bluff.room.adapter.in.web.RoomCodeResolver;
import com.palashvishwas.games.spring_bluff.room.adapter.in.ws.RoomSubscriptionInterceptor.ActorPrincipal;

/**
 * STOMP inbound adapter for chat. Client SEND to {@code /app/rooms/{roomCode}/chat}.
 * Same use case as {@link com.palashvishwas.games.spring_bluff.chat.adapter.in.web.ChatController} (HTTP).
 */
@Controller
public class ChatStompController {

	private final SendChatMessageUseCase sendChatMessageUseCase;
	private final RoomCodeResolver roomCodeResolver;

	public ChatStompController(
			SendChatMessageUseCase sendChatMessageUseCase,
			RoomCodeResolver roomCodeResolver) {
		this.sendChatMessageUseCase = sendChatMessageUseCase;
		this.roomCodeResolver = roomCodeResolver;
	}

	@MessageMapping("/rooms/{roomCode}/chat")
	public void send(
			@DestinationVariable String roomCode,
			@Payload ChatMessageRequest request,
			Principal principal) {
		Actor actor = requireActor(principal);
		Long roomId = roomCodeResolver.requireRoomId(roomCode);
		String code = roomCode.trim().toUpperCase();
		String text = request == null ? null : request.getText();
		sendChatMessageUseCase.send(new SendChatMessageCommand(roomId, code, actor, text));
	}

	private static Actor requireActor(Principal principal) {
		if (principal instanceof ActorPrincipal actorPrincipal) {
			return actorPrincipal.actor();
		}
		throw new UnauthorizedException("Not authenticated on WebSocket");
	}
}
