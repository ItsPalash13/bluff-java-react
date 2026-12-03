package com.palashvishwas.games.spring_bluff.comment.adapter.in.web;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.palashvishwas.games.spring_bluff.comment.adapter.in.web.request.PostCommentRequest;
import com.palashvishwas.games.spring_bluff.comment.adapter.in.web.response.CommentResponse;
import com.palashvishwas.games.spring_bluff.comment.application.command.PostCommentCommand;
import com.palashvishwas.games.spring_bluff.comment.application.port.in.PostCommentUseCase;
import com.palashvishwas.games.spring_bluff.identity.actor.application.port.in.CurrentActor;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.room.adapter.in.web.RoomCodeResolver;

@RestController
@RequestMapping("/api/rooms/{roomCode}/comments")
public class CommentController {

	private final PostCommentUseCase postCommentUseCase;
	private final CurrentActor currentActor;
	private final RoomCodeResolver roomCodeResolver;

	public CommentController(
			PostCommentUseCase postCommentUseCase,
			CurrentActor currentActor,
			RoomCodeResolver roomCodeResolver) {
		this.postCommentUseCase = postCommentUseCase;
		this.currentActor = currentActor;
		this.roomCodeResolver = roomCodeResolver;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("@roomSecurity.canPostComment(#roomCode)")
	public CommentResponse post(
			@PathVariable String roomCode,
			@RequestBody PostCommentRequest request) {
		Actor actor = currentActor.requireActor();
		Long roomId = roomCodeResolver.requireRoomId(roomCode);
		String code = roomCode.trim().toUpperCase();
		String text = request == null ? null : request.getText();
		return CommentResponse.from(
				postCommentUseCase.post(new PostCommentCommand(roomId, code, actor, text)));
	}
}
