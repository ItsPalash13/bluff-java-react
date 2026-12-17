package com.palashvishwas.games.spring_bluff.platform.config;

import java.util.Arrays;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "bluff.cors")
public class CorsOriginsProperties {

	/**
	 * Comma-separated origin patterns. Override with
	 * {@code BLUFF_CORS_ALLOWED_ORIGIN_PATTERNS} in production.
	 */
	private List<String> allowedOriginPatterns = List.of(
			"http://localhost:5173",
			"http://127.0.0.1:5173",
			"http://*:5173");

	public List<String> getAllowedOriginPatterns() {
		return allowedOriginPatterns;
	}

	public void setAllowedOriginPatterns(List<String> allowedOriginPatterns) {
		if (allowedOriginPatterns == null || allowedOriginPatterns.isEmpty()) {
			return;
		}
		this.allowedOriginPatterns = allowedOriginPatterns.stream()
				.flatMap(value -> Arrays.stream(value.split(",")))
				.map(String::trim)
				.filter(s -> !s.isEmpty())
				.toList();
	}
}
