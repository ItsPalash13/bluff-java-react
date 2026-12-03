package com.palashvishwas.games.spring_bluff.comment.application.service;

import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.palashvishwas.games.spring_bluff.comment.application.command.PostCommentCommand;
import com.palashvishwas.games.spring_bluff.comment.application.port.in.PostCommentUseCase;
import com.palashvishwas.games.spring_bluff.comment.application.port.out.CommentEventPublisher;
import com.palashvishwas.games.spring_bluff.comment.application.result.CommentRealtimeEvent;
import com.palashvishwas.games.spring_bluff.comment.application.result.CommentView;
import com.palashvishwas.games.spring_bluff.platform.exception.ForbiddenException;
import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;
import com.palashvishwas.games.spring_bluff.room.application.port.in.RoomMembershipQuery;
import com.palashvishwas.games.spring_bluff.room.application.port.out.RoomMemberRepository;

/**
 * Fan-out only: no persistence. Publishes {@code COMMENT_ADDED} for live subscribers.
 */
@Service
public class PostCommentService implements PostCommentUseCase {

	private static final int MAX_LENGTH = 500;

	private final RoomMembershipQuery membershipQuery;
	private final RoomMemberRepository roomMemberRepository;
	private final CommentEventPublisher eventPublisher;

	public PostCommentService(
			RoomMembershipQuery membershipQuery,
			RoomMemberRepository roomMemberRepository,
			CommentEventPublisher eventPublisher) {
		this.membershipQuery = membershipQuery;
		this.roomMemberRepository = roomMemberRepository;
		this.eventPublisher = eventPublisher;
	}

	@Override
	public CommentView post(PostCommentCommand command) {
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
		CommentRealtimeEvent event = CommentRealtimeEvent.added(
				command.roomCode(),
				id,
				command.actor(),
				displayName,
				text,
				now);
		eventPublisher.publish(event);
		return CommentView.from(event);
	}

	private static String normalize(String text) {
		if (text == null || text.isBlank()) {
			throw new ValidationException("Comment text is required");
		}
		String trimmed = text.trim();
		if (trimmed.length() > MAX_LENGTH) {
			throw new ValidationException("Comment must be at most " + MAX_LENGTH + " characters");
		}
		return trimmed;
	}
}
