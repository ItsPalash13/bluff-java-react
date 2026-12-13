package com.palashvishwas.games.spring_bluff.feed.application.port.in;

import com.palashvishwas.games.spring_bluff.feed.application.command.PostUserFeedItemCommand;
import com.palashvishwas.games.spring_bluff.feed.application.result.FeedItemView;

public interface PostUserFeedItemUseCase {

	FeedItemView send(PostUserFeedItemCommand command);
}
