package com.palashvishwas.games.spring_bluff.feed.application.port.out;

import com.palashvishwas.games.spring_bluff.feed.application.result.FeedRealtimeEvent;

public interface FeedEventPublisher {

	void publish(FeedRealtimeEvent event);
}
