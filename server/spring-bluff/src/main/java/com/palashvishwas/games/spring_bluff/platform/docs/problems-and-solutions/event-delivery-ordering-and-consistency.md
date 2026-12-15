# Event delivery, ordering, and consistency

## What is there

The server is the only writer. `GameLifecycleService.withGameLock` serializes mutations per room. Each accepted mutation increments `Game.revision` and publishes a `GameRealtimeEvent` that carries a full public `GameSnapshot` (not a delta). Hands are not in the broadcast; a player loads their hand with `GET /api/rooms/{code}/game`.

One mutation can emit two frames with the same revision. A challenge that clears the pile publishes the action and then `GAME_FLUSHED`, both from the same saved game. `GAME_ENDED` is the same pattern. Revision numbers states, not frames.

Publish goes through `SimpMessagingTemplate` to `/topic/rooms/{code}` on the in-JVM simple broker. That broker does not queue for offline subscribers and does not replay. A dropped frame or a disconnected client never sees that message. Messages on one live connection stay in send order. The client also learns state from HTTP (`play`, `pass`, `challenge`, and `GET /game`), so arrival order across those two channels is not game order.

The turn timer already ignores a firing whose revision is no longer current (`handleTurnTimeout`).

The client keeps one watermark, `revisionRef`, and uses it only for room events. Each room event carries a full room view, so an older room revision is dropped and a newer one replaces the room. Game frames have no top-level revision; `game.revision` sits inside the snapshot and is not checked.

Game handling in `RoomPage`:

- `GAME_STARTED`, `GAME_CARDS_PLAYED`, `GAME_PASSED`, `GAME_FLUSHED`, `GAME_CHALLENGED` call `refreshGame()` (`GET /game`). The snapshot on the frame is used only if that GET fails.
- Timeout, disconnect, reconnect, remove, and end apply `event.game` directly.
- The acting player's own `play` / `pass` / `challenge` response is applied through `applyGame`.
- `applyGame` always calls `setGame`. It does not compare `game.revision`.

`RoomRealtimeProvider` refetches the room on every STOMP subscribe, including reconnect. It does not refetch the game. The game is loaded when the room code is set, not when the socket comes back.

Room revision and game revision are separate counters. Feed lines are a third stream, deduped by message id, with no history pull.

## Problems

- A missed game frame is silent. Nothing compares `game.revision` to the last applied one, so the client cannot tell that it skipped states. It stays on the old board until some later frame happens to trigger a refresh.
- `applyGame` and the direct `setGame(event.game)` paths trust arrival order. Two overlapping `GET /game` calls can finish out of order and paint an older revision on top of a newer one. The same race exists between a player's own HTTP response and a socket-triggered refetch. A delayed timeout or end frame can roll the board backward.
- A duplicate frame is applied again. With no watermark, a retry or a second delivery is not a no-op.
- Reconnect restores the room and not the game. Events missed while the socket was down stay missing until another game frame arrives.
- Private hands are not on the topic. Replaying missed room-topic frames would still leave the hand stale.
- The server does not wait for clients, so a slow or disconnected player does not block the table. That client also has no catch-up other than luck of the next frame.

## Solution

Keep a game watermark separate from the room watermark. Every place that learns game state — socket frame, `GET /game`, and the HTTP response from the player's own command — goes through one apply path:

| Incoming `game.revision` | Action |
|---|---|
| Less than the watermark | Drop it. Late or duplicate. |
| Equal to the watermark | Do not replace state. A second frame at this revision (`GAME_FLUSHED`, `GAME_ENDED`) may still drive a toast. |
| Greater than the watermark | Replace public state and advance the watermark, including jumps of more than 1. |

A gap means frames were missed. Snapshot N already contains the effects of the skipped revisions, so the client applies it and jumps. Recovery is that snapshot, not a replay of the missed frames. `GET /game` also returns that player's hand, which the topic never had.

On every subscribe, including reconnect, pull the room and the game, then run both through their watermarks. A fetch that returns after a newer socket snapshot loses, because its revision is lower.

The server stays as it is: one lock, revision increases only there, snapshot taken from the game just saved, publish after the lock is released, no client acks. A command may carry the revision the client displayed; if the server has moved on, reject it and let that client pull.

A short server ring buffer of recent frames is only for replaying missed toasts or animations. If the client's watermark is older than the buffer, return the current snapshot and let the client jump.
