package com.palashvishwas.games.spring_bluff.room.application.port.in;

import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomDetailView;

/**
 * websoc6 / websoc8 — Presence API used by WS adapters.
 * Implemented by {@code RoomPresenceService}.
 */
public interface RoomPresencePort {

	/** websoc6 — Mark online for this socket; may publish room events. */
	RoomDetailView attach(Long roomId, Actor actor, String connectionId);

	/** websoc8 — Socket gone; last connection starts grace (websoc8.1). */
	void detach(Long roomId, Actor actor, String connectionId);

	/** websoc4 — Used by subscribe gate: already a member? */
	boolean isMember(Long roomId, Actor actor);
}
