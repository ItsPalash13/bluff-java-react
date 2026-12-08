# Room WebSocket — files, wiring, events

How `adapter.in.ws` connects to presence and STOMP. HTTP still owns create/join/leave/remove; WebSocket only carries presence + push.

**Terminology + diagrams (channels, interceptor, `/app` vs `/topic`, publishers):**  
[platform messaging STOMP guide](../../platform/messaging/docs/stomp-guide.md)

**Heartbeats, Chrome throttle, grace, client reconnect:**  
[fault-tolerant WebSockets](../../platform/messaging/docs/fault-tolerant-websockets.md)

Related: [call-graph.md](./call-graph.md), repo [horizontal scaling notes](../../../../../../../../../../../docs/room-horizontal-scaling.md).

---

## `websoc*` stage tags (search in code)

Same number = same stage; decimals = sub-steps. Higher number = later / deeper in the runtime path.

| Tag | Stage | Where |
|---|---|---|
| `websoc1` | Shared config: endpoint + broker | `platform.messaging.WebSocketConfig` |
| `websoc1.1`–`1.3` | Heartbeat scheduler / broker / `/ws` | `platform.messaging.WebSocketConfig` |
| `websoc1.4` | Register room inbound interceptor | `room…RoomWebSocketConfig` |
| `websoc2` | Handshake copies HTTP session → WS session | `HttpSessionHandshakeInterceptor` in platform config |
| `websoc3` | CONNECT — who are you? | `RoomSubscriptionInterceptor` + `WsActorResolver` (`websoc3.1`) |
| `websoc4` | SUBSCRIBE gate — already a member? | `RoomSubscriptionInterceptor.authorizeSubscribe` |
| `websoc5` | Broker adds you to the topic | Spring SimpleBroker (JAR) — only commented at config / after authorize |
| `websoc6` | Mark online (`attach`) | `RoomSessionSubscribeListener` → `RoomPresenceService` |
| `websoc6.1` | App publish → Spring `ApplicationEvent` | `eventPublisher.publish` / `SpringRoomEventPublisher` |
| `websoc7` | STOMP deliver to browsers | `RoomStompEventPublisher.convertAndSend` |
| `websoc8` | Detach / disconnect | Interceptor + `RoomSessionDisconnectListener` → `detach` |
| `websoc8.1` | 30s grace then remove | `RoomPresenceService` scheduler → `MemberRemovalService` |

Grep tip: search `websoc` under `room/`.

---

## File map (`adapter.in.ws`)

| Class | Kind | Role |
|---|---|---|
| `RoomWebSocketConfig` | `@Configuration` | Registers `RoomSubscriptionInterceptor` on the inbound channel |
| `WsActorResolver` | `@Component` | Resolve `Actor` from WS session (SecurityContext + anonymous id) |
| `RoomSubscriptionInterceptor` | `ChannelInterceptor` | Authorize CONNECT/SUBSCRIBE; stash session attrs; detach on UNSUBSCRIBE/DISCONNECT |
| `RoomSessionSubscribeListener` | `@EventListener` | After subscribe is registered → `RoomPresencePort.attach` |
| `RoomSessionDisconnectListener` | `@EventListener` | Hard socket drop → `RoomPresencePort.detach` |

Outside this package but on the same path:

| Class | Role |
|---|---|
| `platform.messaging.WebSocketConfig` | Shared `/ws` + SimpleBroker + heartbeats |
| `SpringRoomEventPublisher` (`adapter.out.messaging`) | Implements `RoomEventPublisher` → Spring `ApplicationEvent` |
| `RoomStompEventPublisher` (`adapter.out.messaging`) | App event → STOMP `/topic/rooms/{code}` (outbound fan-out) |
| `RoomPresenceService` | Implements `RoomPresencePort` (attach/detach/grace) |
| `MemberRemovalService` | Membership delete after leave / kick / grace expiry |

---

## Connection sequence (happy path)

```text
Browser
  │  WebSocket + STOMP
  ▼
/ws  (platform.messaging.WebSocketConfig + HttpSessionHandshakeInterceptor
      copies HTTP session → WS session attributes)
  │
  ├─ STOMP CONNECT
  │    RoomSubscriptionInterceptor.preSend
  │      └─ WsActorResolver.resolve(accessor)
  │           → ActorPrincipal + attrs["bluff.actor"]
  │
  ├─ STOMP SUBSCRIBE /topic/rooms/{CODE}
  │    RoomSubscriptionInterceptor.authorizeSubscribe
  │      ├─ parse code, RoomCodeResolver.requireRoomId
  │      ├─ RoomPresencePort.isMember  (must already have joined via HTTP)
  │      └─ attrs: bluff.roomId, bluff.roomCode, bluff.actor
  │    …broker registers subscription…
  │    SessionSubscribeEvent
  │      RoomSessionSubscribeListener.onSubscribe
  │        └─ RoomPresencePort.attach(roomId, actor, sessionId)
  │             RoomPresenceService
  │               ├─ roomState.attachConnection
  │               └─ RoomEventPublisher.publish
  │                    ROOM_UPDATED | MEMBER_RECONNECTED
  │                    (skip publish if ADDITIONAL_CONNECTION)
  │
  └─ receives STOMP MESSAGE on /topic/rooms/{CODE}
       from RoomStompEventPublisher (any publisher of RoomRealtimeEvent)
```

Why attach is **not** in the interceptor: `preSend` runs before the broker has the subscription. Attach-then-publish there can miss the new subscriber. `SessionSubscribeEvent` runs after registration.

---

## Disconnect sequence

```text
Polite leave of topic / STOMP DISCONNECT
  RoomSubscriptionInterceptor.handleDetach
    └─ RoomPresencePort.detach(roomId, actor, sessionId)
         clear attrs roomId/roomCode

Hard drop (network, tab kill, heartbeat timeout)
  SessionDisconnectEvent
    RoomSessionDisconnectListener.onDisconnect
      └─ RoomPresencePort.detach(...)   (same port)

RoomPresenceService.detach
  ├─ if not last connection id → return
  ├─ publish MEMBER_DISCONNECTED
  └─ schedule MemberRemovalService.remove(..., GRACE_EXPIRED) in 30s
       cancelled if attach/reconnect happens in time
```

Both detach entry points are intentional (polite vs hard close).

---

## Outbound event path (any use case)

```text
JoinRoomService / RoomPresenceService / MemberRemovalService / …
  └─ RoomEventPublisher.publish(RoomRealtimeEvent)
       SpringRoomEventPublisher
         └─ ApplicationEventPublisher.publishEvent(event)
              RoomStompEventPublisher.onRoomEvent
                └─ SimpMessagingTemplate.convertAndSend(
                     "/topic/rooms/" + event.roomCode(),
                     RoomEventResponse.from(event))
```

Application code never depends on `SimpMessagingTemplate`. The Spring event hop avoids circular wiring with the broker.

---

## Class / method cheat sheet

### `platform.messaging.WebSocketConfig`
- `configureMessageBroker` — SimpleBroker `/topic`, heartbeat `[10000,10000]`, needs `stompBrokerTaskScheduler`
- `registerStompEndpoints` — `/ws`, CORS for Vite, session handshake interceptor

### `RoomWebSocketConfig`
- `configureClientInboundChannel` — registers `RoomSubscriptionInterceptor`

### `WsActorResolver`
- `resolve(StompHeaderAccessor)` — registered user via `SPRING_SECURITY_CONTEXT` in session attrs + `UserQuery`; else anonymous id from `AnonymousSessionKeys` (must exist from prior HTTP `/api/actor/me`)

### `RoomSubscriptionInterceptor`
- Session attr keys: `bluff.actor`, `bluff.roomId`, `bluff.roomCode`
- `preSend` — CONNECT / SUBSCRIBE / UNSUBSCRIBE / DISCONNECT
- `authorizeSubscribe` — membership gate for `/topic/rooms/{code}`
- `handleDetach` — presence detach + clear room attrs
- `ActorPrincipal` — STOMP user principal wrapping `Actor`

### `RoomSessionSubscribeListener`
- `onSubscribe(SessionSubscribeEvent)` — only `/topic/rooms/…`; requires attrs set by interceptor; `attach`

### `RoomSessionDisconnectListener`
- `onDisconnect(SessionDisconnectEvent)` — read attrs; `detach` with `event.getSessionId()`

### `RoomStompEventPublisher` (`adapter.out.messaging`)
- `onRoomEvent(RoomRealtimeEvent)` — map to `RoomEventResponse`, send to topic (outbound; not under `adapter.in.ws`)

---

## `RoomRealtimeEvent` types (what clients see)

| `type` | Typical producer | Meaning |
|---|---|---|
| `MEMBER_JOINED` | `JoinRoomService` | New membership (often still offline until they SUBSCRIBE) |
| `ROOM_UPDATED` | `RoomPresenceService.attach` (`FIRST_ONLINE`) | Detail snapshot; member now online |
| `MEMBER_RECONNECTED` | `RoomPresenceService.attach` (`RECONNECTED`) | Back within grace |
| `MEMBER_DISCONNECTED` | `RoomPresenceService.detach` | Last socket gone; grace started |
| `MEMBER_LEFT` | `MemberRemovalService` | Membership removed (`LEAVE` / `REMOVED` / `GRACE_EXPIRED`) |
| `ADMIN_CHANGED` | `MemberRemovalService` | Oldest member promoted |
| `ROOM_CLOSED` | `MemberRemovalService` | Last member gone; room deleted |
| `ROOM_SNAPSHOT` | (available on event API) | Full resync payload if used |

Same topic also carries **chat** fan-out (sibling module, not room membership):

| `type` | Producer | Meaning |
|---|---|---|
| `CHAT_MESSAGE_ADDED` | `SendChatMessageService` → `ChatStompEventPublisher` | Ephemeral chat; inbound via STOMP SEND `/app/rooms/{code}/chat` (or HTTP POST); see `chat/docs/adapters.md` |

Client also HTTP-resyncs via `GET /api/rooms/{code}` after subscribe (room state only — chat is session-local).

---

## Session attributes contract

Set on CONNECT / successful room SUBSCRIBE; read by subscribe/disconnect listeners:

| Key | Set when | Used for |
|---|---|---|
| `bluff.actor` | CONNECT | identity for authorize + presence |
| `bluff.roomId` | SUBSCRIBE to room topic | attach/detach |
| `bluff.roomCode` | SUBSCRIBE | (stashed; topic uses code in destination) |
| `SPRING_SECURITY_CONTEXT` | HTTP session copy at handshake | `WsActorResolver` |
| anonymous id attr | HTTP earlier | anonymous WS identity |

---

## Heartbeats

Negotiated ~10s both ways (`platform.messaging.WebSocketConfig` + client `roomSocket.js`). Spring closes after ~**30s silence** (interval × 3 in the SimpleBroker JAR). That drives `SessionDisconnectEvent` → detach → **30s** room grace. Full story (Chrome throttle, client `deactivate`→`activate`, what we did not lengthen): [fault-tolerant WebSockets](../../platform/messaging/docs/fault-tolerant-websockets.md).

---

## What WebSocket does **not** do

- Create / join / leave / remove / lock — those are HTTP on `RoomController`
- Authorize “can join” — join is HTTP; WS only checks **already a member** on SUBSCRIBE
- Persist rooms — store is `bluff.room.store`; WS only drives presence overlay + push
