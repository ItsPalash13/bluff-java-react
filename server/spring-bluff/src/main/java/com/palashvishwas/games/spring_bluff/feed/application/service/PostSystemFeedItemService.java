package com.palashvishwas.games.spring_bluff.feed.application.service;

import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.palashvishwas.games.spring_bluff.feed.application.command.PostSystemFeedItemCommand;
import com.palashvishwas.games.spring_bluff.feed.application.port.in.PostSystemFeedItemUseCase;
import com.palashvishwas.games.spring_bluff.feed.application.port.out.FeedEventPublisher;
import com.palashvishwas.games.spring_bluff.feed.application.result.FeedRealtimeEvent;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

/**
 * Server-authored room notices on the feed (no human actor, no persistence).
 */
@Service
public class PostSystemFeedItemService implements PostSystemFeedItemUseCase {

	private static final int MAX_LENGTH = 500;

	private final FeedEventPublisher eventPublisher;

	public PostSystemFeedItemService(FeedEventPublisher eventPublisher) {
		this.eventPublisher = eventPublisher;
	}

	@Override
	public void post(PostSystemFeedItemCommand command) {
		if (command == null || command.roomCode() == null || command.roomCode().isBlank()) {
			throw new ValidationException("Room code is required");
		}
		String text = normalize(command.text());
		eventPublisher.publish(FeedRealtimeEvent.system(
				command.roomCode().trim().toLowerCase(java.util.Locale.ROOT),
				UUID.randomUUID().toString(),
				command.actor(),
				command.displayName(),
				text,
				Instant.now()));
	}

	private static String normalize(String text) {
		if (text == null || text.isBlank()) {
			throw new ValidationException("System feed text is required");
		}
		String trimmed = text.trim();
		if (trimmed.length() > MAX_LENGTH) {
			throw new ValidationException("Feed item must be at most " + MAX_LENGTH + " characters");
		}
		return trimmed;
	}
}
