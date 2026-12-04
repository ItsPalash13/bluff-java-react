package com.palashvishwas.games.spring_bluff.chat.adapter.in.web.request;

/** Shared inbound body for HTTP POST and STOMP SEND. */
public class ChatMessageRequest {

	private String text;

	public String getText() {
		return text;
	}

	public void setText(String text) {
		this.text = text;
	}
}
