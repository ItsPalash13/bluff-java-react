package com.palashvishwas.games.spring_bluff.identity.actor.application.port.in;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;

/**
 * Resolves whoever is performing the current request.
 * Implementation belongs to the web/security adapter; use cases receive {@link Actor} values.
 */
public interface CurrentActor {

	Actor requireActor();
}
