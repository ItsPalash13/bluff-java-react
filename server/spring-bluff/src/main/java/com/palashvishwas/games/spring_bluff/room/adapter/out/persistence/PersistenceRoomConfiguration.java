package com.palashvishwas.games.spring_bluff.room.adapter.out.persistence;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.palashvishwas.games.spring_bluff.room.adapter.out.support.LocalPresenceIndex;

@Configuration
@ConditionalOnProperty(prefix = "bluff.room", name = "store", havingValue = "persistence")
public class PersistenceRoomConfiguration {

	@Bean
	LocalPresenceIndex localPresenceIndex() {
		return new LocalPresenceIndex();
	}
}
