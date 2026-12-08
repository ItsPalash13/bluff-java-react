# Deployment and scaling

Decision record for how Bluff stores state on **one instance** versus **several**, what is
already safe today, and what is still missing before multi-instance works. Covers
`identity`, `auth`, `room` and `game`.

Related (drops, heartbeats, grace, client reconnect):
[fault-tolerant WebSockets](../messaging/docs/fault-tolerant-websockets.md).

---

## Decision (final)

| Deployment | Users, roles, permissions | Rooms and games |
|---|---|---|
| **One instance** (current plan) | SQLite (`sqlite` profile) | Memory (`bluff.room.store=memory`) **or** Redis (`bluff.room.store=redis`) |
| **Several instances** (later) | Central SQL (MySQL or Postgres) | Redis, shared by every instance |

Rules:

- **One instance:** a single JVM owns all live state. Per-room / per-game locks and
  in-memory (or single-process Redis) stores are enough. No sticky routing, no event relay.
- **Several instances:** users must live in one shared database; rooms/games must live in
  one shared store. Redis is preferred for rooms/games because it gives atomic ops
  (`SET NX`), key expiry (presence / grace), and pub/sub (event fan-out).
- **Sticky routing + in-memory** is **not** the chosen multi-instance path (see
  [Why not sticky routing](#why-not-sticky-routing)).

Stay on one instance until game logic is solid. Scale work can wait.

---

## What is where today

| Data | Store today | How to switch |
|---|---|---|
| Users, roles, permissions | SQLite via JPA (`./data/bluff.db`) | `spring.profiles.active=sqlite` (`h2` for tests) |
| Rooms and members | Memory by default | `bluff.room.store=memory\|persistence\|redis` |
| Room presence + room revision counters | In-process (`LocalPresenceIndex` / store revision) even when room store is Redis or JPA | none yet |
| Game | Memory only (`InMemoryGameRepository`) | none yet (`bluff.game.store` not implemented) |
| Anonymous actor id | In-memory `HttpSession` (`bluff.anonymousActorId`) | none yet |
| Live events (STOMP) | In-JVM Spring simple broker (`/topic/rooms/{code}`) | none yet |
| Grace timers (30s then remove) | In-JVM `ScheduledExecutorService` in `RoomPresenceService` | none yet |

Important clarifications:

- **SQLite does not hold rooms today.** `bluff.room.store` defaults to `memory`. Only
  user/auth tables are in SQLite. A second process therefore cannot see rooms created in
  the first process, even though both share the same SQLite file for users.
- **`bluff.room.store=persistence`** writes rooms/members to SQL, but presence and revision
  bumping still use local indexes. Not enough for multi-instance by itself.
- **`bluff.room.store=redis`** stores rooms/members in Redis, but presence, games, grace
  timers and STOMP delivery stay local to the JVM that handled the request.
- **Games are always memory-only** right now. Restarting the server drops every in-progress
  game regardless of room store mode.

---

## One instance (what we run)

### Recommended config

- Profile: `sqlite`
- Room store: `memory` (simplest) or `redis` (survives app restart for rooms only; still
  loses games and presence)
- Single process behind the reverse proxy / IDE run

### Concurrency model (already applied)

- **`RoomLockRegistry`:** one `ReentrantLock` per `roomId`. Used by join, remove, presence
  attach/detach, lock/unlock.
- **Game locks:** one lock per room code inside `GameLifecycleService`.
- **Lock order:** never hold a game lock while taking a room lock. Room writes publish
  STOMP events **after** releasing the room lock so game listeners cannot deadlock.
- **`RoomMemberRepository.insert`:** put-if-absent / unique (memory, Redis, JPA).
- **`GameRepository.saveIfNoActive`:** atomic “create only if no `IN_PROGRESS` game”.
- **Grace expiry:** under the room lock, `GRACE_EXPIRED` re-checks `isOnline` before remove.
- **Listener isolation:** `GameRoomEventListener` and the grace-timer task catch and log;
  game failures must not break room removal.

Games and (in memory mode) rooms are still lost on process restart. That is accepted for
one-instance development.

---

## Several instances: what must change

### 1. Identity and users

Registered users already sit in JPA. On multiple machines, SQLite is the wrong shared store
(file-local, weak under concurrent writers). Move to MySQL/Postgres.

Also:

- Replace `spring.jpa.hibernate.ddl-auto=update` with Flyway/Liquibase migrations.
- Make `AuthorizationCatalogSeeder` safe under concurrent startups (unique constraints +
  ignore duplicate inserts), or run catalog seed once as a migration.
- **Anonymous actors are not in any DB.** The UUID is created and stored in the HTTP
  session. Without a shared session or a signed cookie/token, a user who lands on another
  instance gets a new anonymous id and is no longer a room member.
  Options: Spring Session (Redis/JDBC), or a signed cookie holding the anonymous UUID.
- WebSocket identity (`WsActorResolver`) is copied from that same session at handshake, so
  it follows whichever identity fix you pick.

### 2. Rooms, presence and timers

Shared Redis for rooms is necessary but not sufficient:

- Move **presence** out of `LocalPresenceIndex` into Redis (connection sets / online flags),
  or a member can look offline when their sockets are on another instance.
- Move **grace timers** out of the local scheduler. Prefer Redis key expiry or a stored
  deadline + sweeper so any instance can expire a member and a restart does not leave
  ghosts in the room forever.
- Keep atomic join/seat checks (already sketched for one instance; Redis needs
  `HSETNX` / Lua equivalents under multi-writer load).

### 3. Game store

- Add `bluff.game.store=memory|redis` mirroring rooms.
- Redis `GameRepository` with atomic start (`SET NX` or Lua) — memory already has
  `saveIfNoActive`.
- Optional optimistic `version` on `Game` for stale-write detection under concurrent
  mutators.

### 4. Game event revision (doable now; required harder under scale)

Room events already carry a monotonic `revision`. Game events do **not** yet
(`GameRealtimeEvent` has `type`, `roomCode`, `game`, `subject`, `reason` only).

**What “add revision” means:** on each game mutation, bump a counter for that room’s game
and include it on every game STOMP payload. The client keeps `lastGameRevision` and
ignores events with `revision <= lastGameRevision`.

Example payloads after the change:

```json
{ "type": "GAME_STARTED", "roomCode": "ABCDEF", "revision": 1, "game": { ... } }
{ "type": "GAME_PLAYER_DISCONNECTED", "roomCode": "ABCDEF", "revision": 2, "game": { ... } }
{ "type": "GAME_PLAYER_REMOVED", "roomCode": "ABCDEF", "revision": 3, "game": { ... }, "reason": "GRACE_EXPIRED" }
```

Client sketch:

```js
let lastGameRevision = 0;
// on GAME_* message:
if (e.revision <= lastGameRevision) return;
lastGameRevision = e.revision;
applyGameState(e.game);
```

Why it helps on one instance too: reconnect, duplicate delivery, or a delayed disconnect
event arriving after a newer remove must not roll the UI backwards.

Why it was listed under “scale”: out-of-order delivery becomes common once an event relay
fans messages across instances. There is no technical reason not to add revision on one
instance first.

### 5. Event relay for STOMP (multi-instance only)

**What exists today**

```text
HTTP/WS request → use case → Spring ApplicationEvent
  → *StompEventPublisher → SimpMessagingTemplate
  → in-JVM SimpleBroker → only sockets on THIS process
```

If Alice is connected to instance A and Bob to instance B, and Alice starts a game on A,
Bob never sees `GAME_STARTED` even if Redis holds the game state. The broker does not
cross process boundaries.

**What “add an event relay” means**

A shared bus between instances so every process can push STOMP to its own clients:

```text
Instance A: mutate state → publish to Redis pub/sub (or RabbitMQ)
Instance B: subscribe → convertAndSend(/topic/rooms/{code}, payload)
```

Options:

| Approach | Idea |
|---|---|
| Redis pub/sub | Same Redis as room/game store; each instance publishes room/game events and all instances forward to local STOMP |
| External broker | RabbitMQ / Redis with Spring’s STOMP broker relay so the broker itself is shared |
| Hybrid | Keep application events locally; bridge only the outbound STOMP payloads |

Without a relay, multi-instance realtime (join, leave, start game, presence) is broken even
when the database/Redis is shared.

You do **not** need a relay while running a single instance.

---

## Why not sticky routing

Sticky routing = send all traffic for a given room to one JVM and keep rooms/games in
memory on that JVM.

Rejected as the main multi-instance plan because:

- **Admin dashboard.** `VIEW_ALL_ROOMS` / `ListRoomsService.findAllOpen()` only sees rooms
  on the instance that answers. The list request is not tied to a room code, so there is
  nothing to stick on. Fixing that needs a shared index or scatter-gather — most of the
  cost of shared Redis anyway.
- **WebSocket.** Connect is to `/ws` with no room code. Routing by room needs the client to
  pass the room at connect (e.g. `/ws?room=CODE`) or similar.
- **Create room.** No code exists yet; ownership would have to be encoded in the code or
  assigned after create.
- **Restarts / rebalance.** In-memory rooms and games vanish; overlapping owners during
  rebalance are hard.
- **Sessions.** Anonymous identity must still be shared or verifiable on the owning
  instance.

Sticky remains a possible shortcut only if losing games on restart is acceptable and the
dashboard uses a small shared summary index. The chosen path is **shared Redis for rooms
+ central SQL for users**.

---

## Known races (one-instance fixes applied)

| Where | Problem | Status on one instance |
|---|---|---|
| `JoinRoomService.join` | Seat count race / 5th player | Fixed: `RoomLockRegistry` + seat check under lock |
| Double join upsert | Silent overwrite | Fixed: `RoomMemberRepository.insert` |
| Grace expiry vs reconnect | Timer removes after reconnect | Fixed: `GRACE_EXPIRED` re-checks `isOnline` under room lock |
| `MemberRemovalService.remove` | Global sync; publish while locked | Fixed: per-room lock; events after unlock |
| `CreateRoomService` | Room without admin on mid-fail | Fixed: `@Transactional` + `insert` |
| Event / grace timer failures | Game listener breaks room; timer silent | Fixed: try/catch + log |
| `GameLifecycleService.start` | Lock fail leaves orphan game | Fixed: delete game on lock failure; `saveIfNoActive` |

Under several instances, Java locks alone are not enough: the same checks need Redis/SQL
atomic operations (unique constraints, `SET NX`, Lua, etc.).

### Lock ordering (one instance)

- Room mutations hold `RoomLockRegistry` only for writes; publish **after** unlock.
- Game mutations use a per-room-code lock; `start` releases the game lock before
  `lockRoom`, so it never holds the game lock while taking the room lock.

---

## Transactions

- Game state is in memory today: `@Transactional` does not roll it back.
- When games (or room persistence) use SQL:
  - put `@Transactional` on public use-case methods (not private same-class helpers);
  - enforce “one active game per room” with a unique constraint / row lock, not a JVM
    monitor (the monitor is released before the transaction commits);
  - publish STOMP after commit (`@TransactionalEventListener(AFTER_COMMIT)`).
- Default `READ_COMMITTED` does not stop two concurrent check-then-insert races; use a
  unique constraint, `SELECT ... FOR UPDATE`, or `@Version`.
- Redis: use `SET NX`, Lua, or `WATCH`/`MULTI`/`EXEC`. Redis “transactions” have no
  rollback.

---

## Suggested order of work

### Done on one instance

- Per-room / per-game locks, insert-if-absent, grace re-check, listener isolation,
  `saveIfNoActive`, start compensation if room lock fails.

### Sensible next (still one instance)

1. **Add `revision` to game events** (match room events; helps clients now).
2. Optional: `bluff.game.store` switch with a Redis implementation (prepare for scale
   without flipping multi-instance yet).

### When moving to several instances

1. Central SQL for users + shared sessions or signed anonymous tokens.
2. Presence + grace timers in Redis.
3. Redis game repository with atomic start.
4. **STOMP event relay** across instances.
5. Migrations instead of `ddl-auto=update`; concurrent-safe catalog seed.

### Tests worth keeping / adding

- Many threads join one room → exactly 4 seated players.
- Many threads start a game → exactly one succeeds.
- Reconnect at grace expiry → member stays.
- Throwing game listener → member still removed.
- (When revision exists) client / unit test ignores stale game revision.
