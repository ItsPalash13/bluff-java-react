package com.palashvishwas.games.spring_bluff.comment.application.port.out;

import com.palashvishwas.games.spring_bluff.comment.application.result.CommentRealtimeEvent;

public interface CommentEventPublisher {

	void publish(CommentRealtimeEvent event);
}
