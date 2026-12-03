package com.palashvishwas.games.spring_bluff;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration;
import org.springframework.boot.data.redis.autoconfigure.DataRedisReactiveAutoConfiguration;
import org.springframework.boot.data.redis.autoconfigure.DataRedisRepositoriesAutoConfiguration;

/**
 * Redis auto-config is excluded so {@code bluff.room.store=memory|persistence} can run without a Redis
 * server. Redis beans are created only by {@code RedisRoomConfiguration} when store=redis.
 */
@SpringBootApplication(exclude = {
		DataRedisAutoConfiguration.class,
		DataRedisReactiveAutoConfiguration.class,
		DataRedisRepositoriesAutoConfiguration.class
})
public class SpringBluffApplication {

	public static void main(String[] args) {
		SpringApplication.run(SpringBluffApplication.class, args);
	}

}
