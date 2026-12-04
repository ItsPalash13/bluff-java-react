package com.palashvishwas.games.spring_bluff.chat.application.service;

import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.palashvishwas.games.spring_bluff.chat.application.command.SendChatMessageCommand;
import com.palashvishwas.games.spring_bluff.chat.application.port.in.SendChatMessageUseCase;
import com.palashvishwas.games.spring_bluff.chat.application.port.out.ChatEventPublisher;
import com.palashvishwas.games.spring_bluff.chat.application.result.ChatMessageView;
import com.palashvishwas.games.spring_bluff.chat.application.result.ChatRealtimeEvent;
import com.palashvishwas.games.spring_bluff.platform.exception.ForbiddenException;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;
import com.palashvishwas.games.spring_bluff.room.application.port.in.RoomMembershipQuery;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomMemberRepository;

/**
 * Fan-out only: no persistence. Publishes {@code CHAT_MESSAGE_ADDED} for live subscribers.
 * Shared by HTTP and STOMP inbound adapters.
 */
@Service
public class SendChatMessageService implements SendChatMessageUseCase {

	private static final int MAX_LENGTH = 500;

	private final RoomMembershipQuery membershipQuery;
	private final RoomMemberRepository roomMemberRepository;
	private final ChatEventPublisher eventPublisher;

	public SendChatMessageService(
			RoomMembershipQuery membershipQuery,
			RoomMemberRepository roomMemberRepository,
			ChatEventPublisher eventPublisher) {
		this.membershipQuery = membershipQuery;
		this.roomMemberRepository = roomMemberRepository;
		this.eventPublisher = eventPublisher;
	}

	@Override
	public ChatMessageView send(SendChatMessageCommand command) {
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
		ChatRealtimeEvent event = ChatRealtimeEvent.added(
				command.roomCode(),
				id,
				command.actor(),
				displayName,
				text,
				now);
		eventPublisher.publish(event);
		return ChatMessageView.from(event);
	}

	private static String normalize(String text) {
		if (text == null || text.isBlank()) {
			throw new ValidationException("Chat message text is required");
		}
		String trimmed = text.trim();
		if (trimmed.length() > MAX_LENGTH) {
			throw new ValidationException("Chat message must be at most " + MAX_LENGTH + " characters");
		}
		return trimmed;
	}
}
