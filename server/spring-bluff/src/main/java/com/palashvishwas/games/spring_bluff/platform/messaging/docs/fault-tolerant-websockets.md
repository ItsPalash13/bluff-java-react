# Fault-tolerant WebSockets

How Bluff survives brief socket drops without kicking people from rooms or leaving the
UI stuck on “reconnecting.” Covers heartbeats, browser throttling, Spring’s silence
timeout, client reconnect, and room/game grace.

Companion docs:

- Wiring + event types: [room/docs/websocket.md](../../../room/docs/websocket.md)
- STOMP terms: [stomp-guide.md](./stomp-guide.md)
- Multi-instance limits: [deployment-and-scaling.md](../../docs/deployment-and-scaling.md)
- Client reconnect: `client/react-bluff/src/ws/roomSocket.js`

---

## Goal

| Layer | Wanted behavior |
|---|---|
| Transport | Detect dead sockets; allow a clean new connection |
| Presence | Mark offline on drop; stay in the room for a short grace |
| Client UI | Show reconnecting, then connected again — never stuck forever |
| Game | Player → `DISCONNECTED` during grace; seat removed only if grace expires |

Fault tolerance here means **recover from short drops**, not survive process restart or
multi-instance STOMP (those are separate — see deployment doc).

---

## Two clocks (do not mix them)

| Clock | Typical value | Who owns it | What it does |
|---|---|---|---|
| **Heartbeat silence** | **30s** (= 10s × 3) | Spring SimpleBroker (JAR) | Closes the STOMP/WebSocket session |
| **Room grace** | **30s** after that close | `RoomPresenceService.GRACE_SECONDS` | Removes membership if still offline |

Timeline after Chrome stops sending heartbeats:

```text
last good heartbeat
        │
        │  ~10s × 3 silence (Spring, not our code)
        ▼
  socket closed → SessionDisconnectEvent → detach
        │  publish MEMBER_DISCONNECTED
        │  game listener → PlayerStatus.DISCONNECTED
        │
        │  GRACE_SECONDS = 30
        ▼
  still offline? → MemberRemovalService GRACE_EXPIRED → MEMBER_LEFT
  reconnected in time? → cancel grace / re-check isOnline → stay in room
```

---

## Heartbeats

### What we configure (interval only)

Server (`platform.messaging.WebSocketConfig`):

```java
.setHeartbeatValue(new long[] { 10000, 10000 })
```

Client (`roomSocket.js`):

```js
heartbeatIncoming: 10000,
heartbeatOutgoing: 10000,
```

Meaning: each side expects activity about every **10 seconds**.

### What we do **not** configure (dead-after silence)

Spring’s `SimpleBrokerMessageHandler` hard-codes:

```text
HEARTBEAT_MULTIPLIER = 3
readInterval ≈ max(clientInterval, serverInterval) * 3
```

With 10s intervals → **~30 seconds of silence** before Spring closes the session.

That multiplier is **inside the Spring JAR**, not in Bluff code. Raising only the
configured interval (e.g. to 25s) would also stretch the silence window (25s × 3).

Client `@stomp/stompjs` has a similar tolerance (`heartbeatGracePeriods` /
`heartbeatToleranceMultiplier`) when checking incoming PONGs.

### Why heartbeats exist

Without them, a silent network death (laptop sleep, proxy drop, killed tab) can leave
presence “online” forever. Missed beats → hard disconnect → `RoomSessionDisconnectListener`
→ `detach`.

---

## Why Chrome drops in the background

Chrome **throttles timers** in background tabs (CPU / battery). The STOMP client relies on
JS timers to send outgoing heartbeats.

Typical local scenario:

1. Room open in Cursor (or another window) **and** in Chrome.
2. Focus moves to Cursor → Chrome tab is backgrounded.
3. Heartbeat timers fire late or rarely.
4. Server sees ~30s silence → closes the socket.
5. Chrome UI shows disconnected / starts reconnect.

This is **browser behavior**, not a random server kick. Cursor’s embedded browser can
behave differently under focus; Chrome is stricter when backgrounded.

---

## Disconnect paths (server)

| Kind | Trigger | Entry |
|---|---|---|
| Polite | UNSUBSCRIBE / STOMP DISCONNECT | `RoomSubscriptionInterceptor` → `detach` |
| Hard | Network drop, tab kill, **heartbeat timeout** | `RoomSessionDisconnectListener` → `detach` |

`RoomPresenceService.detach`:

1. If not the **last** connection for that actor → no presence change.
2. Else publish `MEMBER_DISCONNECTED`, start **30s** grace (`websoc8.1`).
3. Grace expiry → `MemberRemovalService.remove(..., GRACE_EXPIRED)`.
4. Reconnect (`attach` with `RECONNECTED`) cancels grace / marks online again.

### Race we fixed (grace vs reconnect)

Problem: grace timer could remove a member who had already reconnected.

Fix: under `RoomLockRegistry`, `GRACE_EXPIRED` **re-checks `isOnline`** before remove.
Also: publish STOMP **after** releasing the room lock; grace/game listeners use try/catch
so failures do not break room removal.

See deployment doc “Known races.”

---

## Client reconnect (the real stuck-UI bug)

### Problem

After an unexpected WebSocket close, with `reconnectDelay: 0`, `@stomp/stompjs` keeps
`client.active === true`. Calling `activate()` again is a **no-op** (“Already active”).
The UI stayed on **reconnecting** forever even though the drop itself was normal.

### Solution (`roomSocket.ts`)

1. Built-in stomp reconnect stays **off** (`reconnectDelay: 0`) so it cannot race our path.
2. On `onWebSocketClose` → schedule reconnect with exponential backoff (+ jitter), capped
   at 15s.
3. Reconnect must **`deactivate({ force: true })` then `activate()`** — never `activate()`
   alone while still “active.”
4. On success → re-`SUBSCRIBE` `/topic/rooms/{code}` and HTTP resync as before.
5. On `visibilitychange` → visible: if not connected, or tab hidden ≥
   `VISIBILITY_FORCE_RECONNECT_MS` (20s), force the same deactivate→activate path
   (mobile freeze often skips `onWebSocketClose`). Short hide while still connected
   only re-runs `onSubscribed` (HTTP room sync).

```text
WebSocket close
  → onStatus('reconnecting')
  → await client.deactivate({ force: true })
  → client.activate()
  → onConnect → subscribe again → onStatus('connected')
```

### What we deliberately did **not** do

Lengthening heartbeats or grace (e.g. 25s / 120s) was tried as a workaround and **reverted**.
That only delayed the drop; it did not fix stuck reconnect. The root fix is
deactivate → activate.

---

## Game side (during room grace)

Room does not know about games. `GameRoomEventListener` reacts:

| Room event | Game effect |
|---|---|
| `MEMBER_DISCONNECTED` | `PlayerStatus.DISCONNECTED` |
| `MEMBER_RECONNECTED` | back to connected / active |
| `MEMBER_LEFT` (incl. grace expiry) | seat removed; hand out of play |

So a background-tab blip can show the player offline in-room and disconnected in-game for
up to the grace window, then recover if the client reconnects in time.

---

## Dev pitfalls (looks like WS bugs)

| Symptom | Likely cause |
|---|---|
| Everyone kicked / rooms gone after a save | Spring Boot restart; memory rooms + games wiped |
| WS dies when DevTools “clear” / MEMORY wipe | Tab/session teardown |
| One browser recovers, another stuck | Old client without deactivate→activate |
| Offline after switching windows | Chrome throttle → heartbeat silence → expected drop; reconnect should recover |

Do not treat server restart mid-test as a reconnect failure.

---

## Checklist: what is in place today

| Item | Status |
|---|---|
| 10s heartbeats both ways | Yes |
| Spring ×3 silence → hard disconnect | Framework default (not tunable in Bluff) |
| Dual detach (polite + hard) | Yes |
| 30s room grace + cancel / isOnline re-check | Yes |
| Client deactivate → activate reconnect | Yes |
| Exponential backoff + status callbacks | Yes |
| Game DISCONNECTED during grace | Yes |
| Survive JVM restart | No (memory rooms/games) |
| Multi-instance STOMP relay | No (see deployment doc) |
| Longer grace / heartbeats as “fix” | Rejected; not the root fix |

---

## How to retest locally

1. Hard-refresh clients so they load current `roomSocket.js`.
2. Join from two browsers (e.g. Cursor + Chrome).
3. Focus away from Chrome until it shows reconnecting (~30s silence after throttle).
4. Bring Chrome back (or wait for automatic reconnect).
5. Expect **connected** again and ONLINE if still within **30s grace**.
6. Avoid saving Java / restarting the server during the test.
