package com.palashvishwas.games.spring_bluff.game.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.palashvishwas.games.spring_bluff.platform.exception.ValidationException;

class GameSettingsTest {

	@ParameterizedTest
	@CsvSource({ "2,26", "3,17", "4,13" })
	void maxCardsPerPlayerFollowsSingleDeck(int players, int expectedMax) {
		assertThat(GameSettings.maxCardsPerPlayer(players)).isEqualTo(expectedMax);
	}

	@Test
	void minimumCardsPerPlayerIsFive() {
		assertThatThrownBy(() -> GameSettings.of(4)).isInstanceOf(ValidationException.class);
		assertThat(GameSettings.of(5).cardsPerPlayer()).isEqualTo(5);
	}

	@Test
	void validForUsesActualPlayerCount() {
		GameSettings settings = GameSettings.of(20);

		assertThatCode(() -> settings.requireValidFor(2)).doesNotThrowAnyException();
		assertThatThrownBy(() -> settings.requireValidFor(3)).isInstanceOf(ValidationException.class);
		assertThatThrownBy(() -> settings.requireValidFor(4)).isInstanceOf(ValidationException.class);
	}

	@Test
	void playerCountMustBeBetweenTwoAndFour() {
		GameSettings settings = GameSettings.of(5);

		assertThatThrownBy(() -> settings.requireValidFor(1)).isInstanceOf(ValidationException.class);
		assertThatThrownBy(() -> settings.requireValidFor(5)).isInstanceOf(ValidationException.class);
	}

	@Test
	void totalCardsInPlayIsPlayersTimesCards() {
		assertThat(GameSettings.of(13).totalCardsInPlay(4)).isEqualTo(52);
	}
}
