package com.palashvishwas.games.spring_bluff.chat.adapter.in.web;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.palashvishwas.games.spring_bluff.chat.adapter.in.web.request.ChatMessageRequest;
import com.palashvishwas.games.spring_bluff.chat.adapter.in.web.response.ChatMessageResponse;
import com.palashvishwas.games.spring_bluff.chat.application.command.SendChatMessageCommand;
import com.palashvishwas.games.spring_bluff.chat.application.port.in.SendChatMessageUseCase;
import com.palashvishwas.games.spring_bluff.identity.actor.application.port.in.CurrentActor;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.room.adapter.in.web.RoomCodeResolver;

/**
 * HTTP inbound adapter for chat (kept alongside {@code ChatStompController} to show
 * multiple adapters over the same {@link SendChatMessageUseCase}).
 * Preferred client path is STOMP SEND {@code /app/rooms/{roomCode}/chat}.
 */
@RestController
@RequestMapping("/api/rooms/{roomCode}/chat")
public class ChatController {

	private final SendChatMessageUseCase sendChatMessageUseCase;
	private final CurrentActor currentActor;
	private final RoomCodeResolver roomCodeResolver;

	public ChatController(
			SendChatMessageUseCase sendChatMessageUseCase,
			CurrentActor currentActor,
			RoomCodeResolver roomCodeResolver) {
		this.sendChatMessageUseCase = sendChatMessageUseCase;
		this.currentActor = currentActor;
		this.roomCodeResolver = roomCodeResolver;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("@roomSecurity.canPostChat(#roomCode)")
	public ChatMessageResponse post(
			@PathVariable String roomCode,
			@RequestBody ChatMessageRequest request) {
		Actor actor = currentActor.requireActor();
		Long roomId = roomCodeResolver.requireRoomId(roomCode);
		String code = roomCode.trim().toUpperCase();
		String text = request == null ? null : request.getText();
		return ChatMessageResponse.from(
				sendChatMessageUseCase.send(new SendChatMessageCommand(roomId, code, actor, text)));
	}
}
