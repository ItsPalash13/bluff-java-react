package com.palashvishwas.games.spring_bluff.feed.application.port.in;

import com.palashvishwas.games.spring_bluff.feed.application.command.PostSystemFeedItemCommand;

public interface PostSystemFeedItemUseCase {

	void post(PostSystemFeedItemCommand command);
}
