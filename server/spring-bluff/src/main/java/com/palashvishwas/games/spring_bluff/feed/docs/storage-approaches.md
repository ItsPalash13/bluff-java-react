# Room feed — storage approaches

Sibling module `feed`: ordered live items (user text + system notices) while in a room. Not part of `room` membership/presence, not part of `game`.

## Approach A — Fan-out only (current)

**Server:** validate membership → build a feed item payload → STOMP publish to `/topic/rooms/{code}` → **do not keep** the item.

**Client:** append to React state when `FEED_ITEM_ADDED` / `FEED_SYSTEM_ITEM` arrives.

| Pros | Cons |
|---|---|
| No horizontal-store story for feed yet | Missed WS frames = missed items (HTTP resync won’t recover feed) |

**Use when:** ephemeral lobby feed is enough.

## Approach B — In-memory ring buffer

Keep last N items per room in process memory; optional HTTP history endpoint.

| Pros | Cons |
|---|---|
| Refresh / reconnect can reload recent feed | Lost on process restart |

## Approach C — Persisted store

DB or Redis list of feed items with TTL / retention policy.

| Pros | Cons |
|---|---|
| Works across restarts and (with Redis) instances | Overkill for early lobby feed |

**Use when:** product requires lasting feed or compliance.

## Inbound adapters (v1)

- **Preferred inbound:** STOMP `SEND /app/rooms/{roomCode}/feed` → `FeedStompController` → same use case → `FEED_ITEM_ADDED` on `/topic/rooms/{code}`.
- **Alternate inbound (kept for education):** `POST /api/rooms/{roomCode}/feed` → `FeedController` — second adapter over `PostUserFeedItemUseCase`.

See [adapters.md](./adapters.md).
