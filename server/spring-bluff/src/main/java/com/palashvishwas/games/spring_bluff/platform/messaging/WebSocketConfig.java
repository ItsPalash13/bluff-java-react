package com.palashvishwas.games.spring_bluff.platform.messaging;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.web.socket.server.support.HttpSessionHandshakeInterceptor;

import com.palashvishwas.games.spring_bluff.platform.config.CorsOriginsProperties;

/**
 * websoc1 — Shared STOMP over WebSocket: endpoint + in-JVM broker.
 * Feature modules (e.g. room) register their own inbound interceptors separately.
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

	private final TaskScheduler stompBrokerTaskScheduler;
	private final CorsOriginsProperties corsOrigins;

	public WebSocketConfig(
			@Qualifier("stompBrokerTaskScheduler") TaskScheduler stompBrokerTaskScheduler,
			CorsOriginsProperties corsOrigins) {
		this.stompBrokerTaskScheduler = stompBrokerTaskScheduler;
		this.corsOrigins = corsOrigins;
	}

	/** websoc1.1 — Scheduler so the broker can send heartbeats. */
	@Bean(name = "stompBrokerTaskScheduler")
	static TaskScheduler stompBrokerTaskScheduler() {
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
				.setTaskScheduler(stompBrokerTaskScheduler);
		registry.setApplicationDestinationPrefixes("/app");
	}

	/**
	 * websoc1.3 — Browser dials /ws.
	 * websoc2 — Handshake copies HTTP session onto the WebSocket session.
	 */
	@Override
	public void registerStompEndpoints(StompEndpointRegistry registry) {
		registry.addEndpoint("/ws")
				.setAllowedOriginPatterns(corsOrigins.getAllowedOriginPatterns().toArray(String[]::new))
				.addInterceptors(new HttpSessionHandshakeInterceptor());
	}
}
