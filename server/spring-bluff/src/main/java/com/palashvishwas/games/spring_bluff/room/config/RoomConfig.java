package com.palashvishwas.games.spring_bluff.room.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(RoomStoreProperties.class)
public class RoomConfig {

	private static final Logger log = LoggerFactory.getLogger(RoomConfig.class);

	@Bean
	ApplicationRunner logRoomStoreMode(RoomStoreProperties properties) {
		return args -> log.info("Room store mode: {}", properties.getStore());
	}
}
