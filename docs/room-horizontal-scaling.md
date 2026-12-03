# Room module — horizontal scaling notes

Living checklist for when we run more than one `spring-bluff` instance. Related decision: [ADR 0003](adr/0003-single-node-room-realtime.md).

Update this file when ports, adapters, or broker config change.

## Current deployment assumption

One JVM. Clients that create/join a room and open `/ws` must hit that same process (or sticky routing is meaningless without shared presence/broker).

## What already has ports / adapters

| Concern | Port | Adapters today |
|---|---|---|
| Room aggregate | `RoomRepository` | memory / JPA / Redis |
| Membership | `RoomMemberRepository` | memory / JPA / Redis |
| Snapshot + presence ops used by use cases | `RoomStatePort` | `InMemoryRoomStore`, `PersistentRoomStateAdapter`, `RedisRoomStore` |
| Emit realtime events from application | `RoomEventPublisher` | `SpringRoomEventPublisher` → Spring `ApplicationEvent` → `RoomStompEventPublisher` |

Config switch: `bluff.room.store=memory|persistence|redis` (default `memory`).

## What blocks multi-instance (today)

1. **STOMP SimpleBroker** — `platform.messaging.WebSocketConfig` `enableSimpleBroker("/topic")`. Subscriptions and `convertAndSend` are local to one JVM. A join on instance A does not push to WS clients on instance B.
2. **JVM-local presence** — `LocalPresenceIndex` (and in-memory member connection sets inside `InMemoryRoomStore`): online flags, connection ids, revision counters, grace `ScheduledFuture`s. Used even when `store=redis` or `persistence`.
3. **Local grace scheduler** — `RoomPresenceService` owns a process-local `ScheduledExecutorService` (30s `GRACE_EXPIRED` → `MemberRemovalService`). Another node never sees or cancels that timer.
4. **`bluff.room.store=memory`** — room/membership itself is not shared (separate from presence).

Heartbeats (10s server + client) only detect dead sockets on the node that holds the connection; they do not sync presence across nodes.

## Port / adapter gaps for scale-out

| Gap | Today | Needed later |
|---|---|---|
| Presence store | Embedded in `RoomStatePort` impls + `LocalPresenceIndex` (no swap) | Outbound port e.g. presence/connection/revision/grace, with Redis (or similar) adapter |
| Grace scheduling | Private scheduler in `RoomPresenceService` | Shared delayed work (Redis key TTL + listener, Quartz/DB row, or message delay) so any node can fire/cancel |
| Broker fan-out | Spring config `SimpleBroker`, not behind a port | External STOMP broker (Redis/Rabbit) or relay; sticky sessions alone are insufficient if HTTP commands and WS land on different nodes without shared pub/sub |
| Event bridge | `RoomEventPublisher` is fine | Keep port; ensure STOMP send reaches all instances’ subscribers via shared broker |

## Suggested work order (when scaling)

1. Set `bluff.room.store` to `redis` or `persistence` (shared membership).
2. Extract presence behind a port; implement shared adapter; move grace off the local executor.
3. Replace SimpleBroker with a clustered broker (or Spring’s Redis/Rabbit STOMP relay) so `/topic/rooms/{code}` is cross-instance.
4. Load-test: create on A, join on B, WS subscribe on A and B; disconnect/reconnect across nodes within grace; admin remove while subscriber is on another node.
5. Document session affinity only as an optional optimization, not a correctness requirement.

## Intentionally out of scope until then

- Multi-region room state
- Guaranteed delivery / event log for missed WS frames (clients still HTTP-resync via `GET /api/rooms/{code}`)

## Code map (quick)

- Broker: `platform/messaging/WebSocketConfig.java` (room registers interceptors via `RoomWebSocketConfig`)
- Publish path: `RoomEventPublisher` → `SpringRoomEventPublisher` → `RoomStompEventPublisher`
- Presence use case: `RoomPresenceService` + `RoomPresencePort`
- Local overlay: `room/adapter/out/support/LocalPresenceIndex.java`
- Removal/grace expiry: `MemberRemovalService`
