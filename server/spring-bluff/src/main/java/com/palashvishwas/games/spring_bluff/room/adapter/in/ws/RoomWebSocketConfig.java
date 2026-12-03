package com.palashvishwas.games.spring_bluff.room.adapter.in.ws;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * websoc1.4 — Room-only STOMP inbound gate (membership / presence attrs).
 * Shared /ws + broker live in {@code platform.messaging.WebSocketConfig}.
 */
@Configuration
public class RoomWebSocketConfig implements WebSocketMessageBrokerConfigurer {

	private final RoomSubscriptionInterceptor subscriptionInterceptor;

	public RoomWebSocketConfig(RoomSubscriptionInterceptor subscriptionInterceptor) {
		this.subscriptionInterceptor = subscriptionInterceptor;
	}

	@Override
	public void configureClientInboundChannel(ChannelRegistration registration) {
		registration.interceptors(subscriptionInterceptor);
	}
}
