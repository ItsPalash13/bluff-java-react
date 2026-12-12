package com.palashvishwas.games.spring_bluff.chat.application.service;

import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.palashvishwas.games.spring_bluff.chat.application.command.PostSystemChatMessageCommand;
import com.palashvishwas.games.spring_bluff.chat.application.port.in.PostSystemChatMessageUseCase;
import com.palashvishwas.games.spring_bluff.chat.application.port.out.ChatEventPublisher;
import com.palashvishwas.games.spring_bluff.chat.application.result.ChatRealtimeEvent;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

/**
 * Server-authored room notices on the chat topic (no human actor, no persistence).
 */
@Service
public class PostSystemChatMessageService implements PostSystemChatMessageUseCase {

	private static final int MAX_LENGTH = 500;

	private final ChatEventPublisher eventPublisher;

	public PostSystemChatMessageService(ChatEventPublisher eventPublisher) {
		this.eventPublisher = eventPublisher;
	}

	@Override
	public void post(PostSystemChatMessageCommand command) {
		if (command == null || command.roomCode() == null || command.roomCode().isBlank()) {
			throw new ValidationException("Room code is required");
		}
		String text = normalize(command.text());
		eventPublisher.publish(ChatRealtimeEvent.system(
				command.roomCode().trim().toUpperCase(),
				UUID.randomUUID().toString(),
				text,
				Instant.now()));
	}

	private static String normalize(String text) {
		if (text == null || text.isBlank()) {
			throw new ValidationException("System chat text is required");
		}
		String trimmed = text.trim();
		if (trimmed.length() > MAX_LENGTH) {
			throw new ValidationException("Chat message must be at most " + MAX_LENGTH + " characters");
		}
		return trimmed;
	}
}
