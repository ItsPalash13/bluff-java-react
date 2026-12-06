package com.palashvishwas.games.spring_bluff.game.config;

import java.security.SecureRandom;
import java.util.Random;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.palashvishwas.games.spring_bluff.cards.domain.service.DeckDomainService;

@Configuration
public class GameConfig {

	@Bean
	DeckDomainService deckDomainService() {
		return new DeckDomainService();
	}

	/** Fair shuffle and lead pick; tests inject a seeded {@link Random} instead. */
	@Bean("gameRandom")
	Random gameRandom() {
		return new SecureRandom();
	}
}
