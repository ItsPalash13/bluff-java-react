package com.palashvishwas.games.spring_bluff.game.domain.model.states.round;

import com.palashvishwas.games.spring_bluff.game.domain.model.Round;
import com.palashvishwas.games.spring_bluff.game.domain.model.RoundStatus;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;

/**
 * State pattern for round phase. Today only {@code NEW_ROUND}; later plays / challenge phases.
 */
public interface RoundState {

	RoundStatus status();

	boolean isNewRound();

	Round withLead(Round round, Actor newLead);
}
