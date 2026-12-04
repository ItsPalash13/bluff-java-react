# Room chat — storage approaches

Sibling module `chat`: short text chat while in a room. Not part of `room` membership/presence, not part of `game`.

---

## Approach A — Fan-out only (chosen for v1)

**Server:** validate membership → build a chat message payload → STOMP publish to `/topic/rooms/{code}` → **do not keep** the message.

**Client:** append to React state when `CHAT_MESSAGE_ADDED` arrives (and/or from the HTTP response for the sender).

| Pros | Cons |
|---|---|
| Simplest server; no store/adapters | Refresh / late join / new tab → empty history |
| Matches “live table talk” | No moderation audit trail |
| No horizontal-store story for chat yet | Missed WS frames = missed messages (HTTP resync won’t recover chat) |

**Use when:** ephemeral lobby chat is enough.

---

## Approach B — In-memory buffer on the server

**Server:** keep last N messages per room in the JVM (ring buffer). POST appends + fans out. GET returns recent history. Clear when room is deleted/closed.

| Pros | Cons |
|---|---|
| Refresh / reconnect can reload recent chat | Lost on process restart |
| Still simple (no DB) | Multi-instance needs sticky sessions or shared memory later |

**Use when:** soft history for the life of the room process matters.

---

## Approach C — Persist to disk / DB / Redis

**Server:** write each message to JPA/Redis/etc. GET pages history. Fan-out still used for live push.

| Pros | Cons |
|---|---|
| Durable history, moderation, abuse review | More code, schema, retention policy |
| Works across restarts and (with Redis) instances | Overkill for early lobby chat |

**Use when:** product requires lasting chat or compliance.

---

## Decision (v1)

**Approach A — fan-out only.**

- **Preferred inbound:** STOMP `SEND /app/rooms/{roomCode}/chat` → `ChatStompController` → same use case → `CHAT_MESSAGE_ADDED` on `/topic/rooms/{code}`.
- **Alternate inbound (kept for education):** `POST /api/rooms/{roomCode}/chat` → `ChatController` — second adapter over `SendChatMessageUseCase`.
- No `GET` history API.
- React keeps messages in component state for the current session only (last 50); UI uses the STOMP send path.

Revisit B or C when empty-after-refresh becomes a real complaint, or when game/moderation needs logs.
