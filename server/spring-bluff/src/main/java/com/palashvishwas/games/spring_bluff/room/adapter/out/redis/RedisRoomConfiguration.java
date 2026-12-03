package com.palashvishwas.games.spring_bluff.room.adapter.out.redis;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;

import com.palashvishwas.games.spring_bluff.room.adapter.out.support.LocalPresenceIndex;

@Configuration
@ConditionalOnProperty(prefix = "bluff.room", name = "store", havingValue = "redis")
public class RedisRoomConfiguration {

	@Bean
	LettuceConnectionFactory roomRedisConnectionFactory(
			@Value("${spring.data.redis.host:localhost}") String host,
			@Value("${spring.data.redis.port:6379}") int port) {
		return new LettuceConnectionFactory(new RedisStandaloneConfiguration(host, port));
	}

	@Bean
	StringRedisTemplate stringRedisTemplate(LettuceConnectionFactory roomRedisConnectionFactory) {
		return new StringRedisTemplate(roomRedisConnectionFactory);
	}

	@Bean
	LocalPresenceIndex localPresenceIndex() {
		return new LocalPresenceIndex();
	}
}
