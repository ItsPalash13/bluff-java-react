package com.palashvishwas.games.spring_bluff.feed.adapter.in.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.palashvishwas.games.spring_bluff.feed.application.command.PostSystemFeedItemCommand;
import com.palashvishwas.games.spring_bluff.feed.application.port.in.PostSystemFeedItemUseCase;
import com.palashvishwas.games.spring_bluff.game.application.result.GameRealtimeEvent;
import com.palashvishwas.games.spring_bluff.game.application.result.GameSnapshot;
import com.palashvishwas.games.spring_bluff.game.application.result.PlayerSnapshot;
import com.palashvishwas.games.spring_bluff.game.domain.model.GameStatus;
import com.palashvishwas.games.spring_bluff.game.domain.model.RoundStatus;
import com.palashvishwas.games.spring_bluff.identity.actor.domain.Actor;
import com.palashvishwas.games.spring_bluff.room.application.result.MemberView;
import com.palashvishwas.games.spring_bluff.room.application.result.RoomRealtimeEvent;

/**
 * Turns selected room / game broadcasts into {@code FEED_SYSTEM_ITEM} lines on the feed.
 * Failures are logged and swallowed so presence / game flows never roll back from feed fan-out.
 */
@Component
public class FeedSystemNoticeListener {

	private static final Logger log = LoggerFactory.getLogger(FeedSystemNoticeListener.class);

	private final PostSystemFeedItemUseCase systemFeed;

	public FeedSystemNoticeListener(PostSystemFeedItemUseCase systemFeed) {
		this.systemFeed = systemFeed;
	}

	@EventListener
	public void onRoomEvent(RoomRealtimeEvent event) {
		try {
			String text = roomNotice(event);
			if (text != null) {
				systemFeed.post(new PostSystemFeedItemCommand(event.roomCode(), text));
			}
		} catch (RuntimeException ex) {
			log.error("Failed to post room system feed type={} room={}", event.type(), event.roomCode(), ex);
		}
	}

	@EventListener
	public void onGameEvent(GameRealtimeEvent event) {
		try {
			String text = gameNotice(event);
			if (text != null) {
				systemFeed.post(new PostSystemFeedItemCommand(event.roomCode(), text));
			}
		} catch (RuntimeException ex) {
			log.error("Failed to post game system feed type={} room={}", event.type(), event.roomCode(), ex);
		}
	}

	private static String roomNotice(RoomRealtimeEvent event) {
		return switch (event.type()) {
			case RoomRealtimeEvent.MEMBER_JOINED -> label(event.member()) + " joined";
			case RoomRealtimeEvent.MEMBER_DISCONNECTED -> label(event.member()) + " disconnected";
			case RoomRealtimeEvent.MEMBER_RECONNECTED -> label(event.member()) + " reconnected";
			case RoomRealtimeEvent.MEMBER_LEFT -> {
				String who = label(event.member());
				yield "REMOVED".equals(event.reason()) ? who + " was removed" : who + " left";
			}
			case RoomRealtimeEvent.ADMIN_CHANGED -> label(event.admin()) + " is now admin";
			default -> null;
		};
	}

	private static String gameNotice(GameRealtimeEvent event) {
		return switch (event.type()) {
			case GameRealtimeEvent.GAME_STARTED -> withLead(event, "Game started");
			case GameRealtimeEvent.GAME_CARDS_PLAYED -> cardsPlayedNotice(event);
			case GameRealtimeEvent.GAME_PASSED -> playerLabel(event.game(), event.subject()) + " passed";
			case GameRealtimeEvent.GAME_FLUSHED -> withLead(event, "Pile flushed");
			case GameRealtimeEvent.GAME_CHALLENGED -> withLead(event, challengeNotice(event));
			case GameRealtimeEvent.GAME_TURN_TIMEOUT -> withLead(event, timeoutNotice(event));
			case GameRealtimeEvent.GAME_ENDED, GameRealtimeEvent.GAME_ABORTED -> "Game ended";
			// DISCONNECTED / RECONNECTED / REMOVED: covered by room MEMBER_* (or silent).
			default -> null;
		};
	}

	/**
	 * When the snapshot is a live {@code NEW_ROUND}, append who must open (the lead).
	 */
	private static String withLead(GameRealtimeEvent event, String base) {
		if (base == null) {
			return null;
		}
		GameSnapshot game = event.game();
		if (game == null
				|| game.status() != GameStatus.IN_PROGRESS
				|| game.roundStatus() != RoundStatus.NEW_ROUND
				|| game.lead() == null) {
			return base;
		}
		return base + " — " + playerLabel(game, game.lead()) + " leads";
	}

	private static String challengeNotice(GameRealtimeEvent event) {
		String who = playerLabel(event.game(), event.subject());
		if ("BLUFF_CAUGHT".equals(event.reason())) {
			return who + " challenged — bluff caught";
		}
		if ("HONEST".equals(event.reason())) {
			return who + " challenged — play was honest";
		}
		return who + " challenged";
	}

	private static String timeoutNotice(GameRealtimeEvent event) {
		if ("LEAD_TIMEOUT".equals(event.reason())) {
			return "Lead timed out";
		}
		if ("AUTO_PASS_FLUSH".equals(event.reason())) {
			return "Auto-pass — pile flushed";
		}
		if ("AUTO_PASS".equals(event.reason())) {
			return playerLabel(event.game(), event.subject()) + " auto-passed";
		}
		return "Turn timed out";
	}

	private static String cardsPlayedNotice(GameRealtimeEvent event) {
		GameSnapshot game = event.game();
		int count = game != null ? game.lastPlayCardCount() : 0;
		String cards = count == 1 ? "1 card" : count + " cards";
		String who = playerLabel(game, event.subject());
		if (game != null && game.declaredRank() != null) {
			return who + " played " + cards + " as " + game.declaredRank();
		}
		return who + " played " + cards;
	}

	private static String playerLabel(GameSnapshot game, Actor actor) {
		if (game != null && actor != null && game.players() != null) {
			for (PlayerSnapshot player : game.players()) {
				if (player.actor() != null && player.actor().equals(actor)) {
					if (player.displayName() != null && !player.displayName().isBlank()) {
						return player.displayName().trim();
					}
					break;
				}
			}
		}
		return actorLabel(actor);
	}

	private static String label(MemberView member) {
		if (member == null) {
			return "Someone";
		}
		if (member.displayName() != null && !member.displayName().isBlank()) {
			return member.displayName().trim();
		}
		return actorLabel(member.actor());
	}

	private static String actorLabel(Actor actor) {
		if (actor == null) {
			return "Someone";
		}
		String id = actor.id();
		String shortId = id != null && id.length() > 8 ? id.substring(0, 8) : id;
		return actor.type() + ":" + shortId;
	}
}
