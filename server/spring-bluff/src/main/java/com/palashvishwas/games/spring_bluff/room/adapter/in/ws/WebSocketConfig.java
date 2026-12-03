package com.palashvishwas.games.spring_bluff.room.adapter.in.ws;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.web.socket.server.support.HttpSessionHandshakeInterceptor;

/**
 * websoc1 — Wire the phone line + post office (STOMP over WebSocket).
 * See room/docs/websocket.md tag legend.
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

	private final RoomSubscriptionInterceptor subscriptionInterceptor;
	private final TaskScheduler roomBrokerTaskScheduler;

	public WebSocketConfig(
			RoomSubscriptionInterceptor subscriptionInterceptor,
			@Qualifier("roomBrokerTaskScheduler") TaskScheduler roomBrokerTaskScheduler) {
		this.subscriptionInterceptor = subscriptionInterceptor;
		this.roomBrokerTaskScheduler = roomBrokerTaskScheduler;
	}

	/** websoc1.1 — Scheduler so the broker can send heartbeats. */
	@Bean(name = "roomBrokerTaskScheduler")
	static TaskScheduler roomBrokerTaskScheduler() {
		ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
		scheduler.setPoolSize(1);
		scheduler.setThreadNamePrefix("ws-heartbeat-");
		scheduler.initialize();
		return scheduler;
	}

	/**
	 * websoc1.2 — Enable in-JVM SimpleBroker for /topic (the post office).
	 * websoc5 — Actual "add subscriber to topic" later runs inside this broker (Spring JAR), not our code.
	 */
	@Override
	public void configureMessageBroker(MessageBrokerRegistry registry) {
		registry.enableSimpleBroker("/topic")
				.setHeartbeatValue(new long[] { 10000, 10000 })
				.setTaskScheduler(roomBrokerTaskScheduler);
		registry.setApplicationDestinationPrefixes("/app");
	}

	/**
	 * websoc1.3 — Browser dials /ws.
	 * websoc2 — Handshake copies HTTP session onto the WebSocket session.
	 */
	@Override
	public void registerStompEndpoints(StompEndpointRegistry registry) {
		registry.addEndpoint("/ws")
				.setAllowedOrigins("http://localhost:5173", "http://127.0.0.1:5173")
				.addInterceptors(new HttpSessionHandshakeInterceptor());
	}

	/** websoc1.4 — Every inbound STOMP frame goes through the bouncer first. */
	@Override
	public void configureClientInboundChannel(ChannelRegistration registration) {
		registration.interceptors(subscriptionInterceptor);
	}
}
