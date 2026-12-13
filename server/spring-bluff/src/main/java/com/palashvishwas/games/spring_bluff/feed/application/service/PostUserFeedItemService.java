package com.palashvishwas.games.spring_bluff.feed.application.service;

import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.palashvishwas.games.spring_bluff.feed.application.command.PostUserFeedItemCommand;
import com.palashvishwas.games.spring_bluff.feed.application.port.in.PostUserFeedItemUseCase;
import com.palashvishwas.games.spring_bluff.feed.application.port.out.FeedEventPublisher;
import com.palashvishwas.games.spring_bluff.feed.application.result.FeedItemView;
import com.palashvishwas.games.spring_bluff.feed.application.result.FeedRealtimeEvent;
import com.palashvishwas.games.spring_bluff.platform.exception.ForbiddenException;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;
import com.palashvishwas.games.spring_bluff.room.application.port.in.RoomMembershipQuery;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomMemberRepository;

/**
 * Fan-out only: no persistence. Publishes {@code FEED_ITEM_ADDED} for live subscribers.
 * Shared by HTTP and STOMP inbound adapters.
 */
@Service
public class PostUserFeedItemService implements PostUserFeedItemUseCase {

	private static final int MAX_LENGTH = 500;

	private final RoomMembershipQuery membershipQuery;
	private final RoomMemberRepository roomMemberRepository;
	private final FeedEventPublisher eventPublisher;

	public PostUserFeedItemService(
			RoomMembershipQuery membershipQuery,
			RoomMemberRepository roomMemberRepository,
			FeedEventPublisher eventPublisher) {
		this.membershipQuery = membershipQuery;
		this.roomMemberRepository = roomMemberRepository;
		this.eventPublisher = eventPublisher;
	}

	@Override
	public FeedItemView send(PostUserFeedItemCommand command) {
		String text = normalize(command.text());
		if (membershipQuery.roleInRoom(command.actor(), command.roomId()).isEmpty()) {
			throw new ForbiddenException("Not a member of this room");
		}
		String displayName = roomMemberRepository
				.findByRoomIdAndActor(command.roomId(), command.actor())
				.map(member -> member.getDisplayName())
				.orElse(null);
		Instant now = Instant.now();
		String id = UUID.randomUUID().toString();
		FeedRealtimeEvent event = FeedRealtimeEvent.added(
				command.roomCode(),
				id,
				command.actor(),
				displayName,
				text,
				now);
		eventPublisher.publish(event);
		return FeedItemView.from(event);
	}

	private static String normalize(String text) {
		if (text == null || text.isBlank()) {
			throw new ValidationException("Feed item text is required");
		}
		String trimmed = text.trim();
		if (trimmed.length() > MAX_LENGTH) {
			throw new ValidationException("Feed item must be at most " + MAX_LENGTH + " characters");
		}
		return trimmed;
	}
}
