package com.palashvishwas.games.spring_bluff.comment.application.port.in;

import com.palashvishwas.games.spring_bluff.comment.application.command.PostCommentCommand;
import com.palashvishwas.games.spring_bluff.comment.application.result.CommentView;

public interface PostCommentUseCase {

	CommentView post(PostCommentCommand command);
}
