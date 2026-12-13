package com.palashvishwas.games.spring_bluff.feed.adapter.in.web.request;

/** Shared inbound body for HTTP POST and STOMP SEND. */
public class FeedItemRequest {

	private String text;

	public String getText() {
		return text;
	}

	public void setText(String text) {
		this.text = text;
	}
}
