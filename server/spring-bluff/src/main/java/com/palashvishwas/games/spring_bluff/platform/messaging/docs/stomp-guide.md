# STOMP / WebSocket guide — terms, roles, diagrams

Teaching map for how realtime works in **spring-bluff** (room + feed).  
Companion detail for room wiring: [room/docs/websocket.md](../../../room/docs/websocket.md).  
Drops, heartbeats, grace, reconnect: [fault-tolerant-websockets.md](./fault-tolerant-websockets.md).  
Feed adapters: [feed/docs/adapters.md](../../../feed/docs/adapters.md).

---

## 1. Two prefixes

Configured in `platform.messaging.WebSocketConfig`:

| Prefix | Owner | Purpose in this project |
|---|---|---|
| **`/app`** | Application (`@MessageMapping`) | Client **commands** into the server |
| **`/topic`** | SimpleBroker | Client **subscriptions** + server **broadcasts** |

```text
Client SEND    /app/rooms/{code}/feed     →  FeedStompController
Client SUBSCRIBE /topic/rooms/{code}      →  broker + presence
Server convertAndSend /topic/rooms/{code} →  all subscribers get MESSAGE
```

Spring strips `/app` when matching `@MessageMapping("/rooms/{roomCode}/feed")`.

---

## 2. STOMP frames (protocol words)

| Frame | Who → whom | Meaning |
|---|---|---|
| **CONNECT** | Client → server | Start STOMP session |
| **SUBSCRIBE** | Client → server | “Deliver me messages for this destination” |
| **UNSUBSCRIBE** | Client → server | Stop that subscription |
| **SEND** | Client → server | Command/payload to a destination (usually `/app/...`) |
| **MESSAGE** | Server → client | Delivery on a subscribed destination |
| **DISCONNECT** | Client → server (or implied on socket close) | End session |

**SEND is not “outbound app event.”**  
From the **browser**, SEND goes out. From the **server / hexagonal** view, SEND is **inbound** (like HTTP POST).

---

## 3. Channel (Spring pipe, not a chat room)

A **`MessageChannel`** is an in-memory pipe Spring uses inside the STOMP stack.

| Channel | Direction | This project |
|---|---|---|
| **Client inbound** (`request channel` in many diagrams) | Browser → server | `RoomWebSocketConfig` registers `RoomSubscriptionInterceptor` |
| **Client outbound** (`response channel`) | Server → browser | Default; no custom interceptor |
| **Broker channel** | Into the broker | Internal |

**Destination** (`/topic/rooms/ABCD`) ≠ **channel** (the pipe).  
Destination = address. Channel = conveyor belt.

```text
Browser frame
    → clientInboundChannel  (+ interceptor)
    → /app handler OR broker
    → clientOutboundChannel
    → Browser MESSAGE
```

---

## 4. Channel interceptor hooks

`ChannelInterceptor` methods (official Spring API). **There is no `preMessage`.**

### Send-into-channel (your STOMP inbound path)

| Hook | When |
|---|---|
| **`preSend`** | Before the message enters the channel — auth / stash / block (`return null`) |
| **`postSend`** | After the send attempt (`sent` flag) |
| **`afterSendCompletion`** | Cleanup after send |

Used here: **`RoomSubscriptionInterceptor.preSend`** only.

### Receive-from-channel (pollable channels)

| Hook | When |
|---|---|
| **`preReceive`** | Before pulling a message |
| **`postReceive`** | After message retrieved |
| **`afterReceiveCompletion`** | Cleanup |

**Not used** on the normal STOMP client-inbound path for feed/room. Those frames use the **send-into-channel** hooks above.

```text
Inbound STOMP (real path):
  frame → preSend → channel → postSend → handlers

Pollable receive (not our feed path):
  preReceive → receive() → postReceive
```

---

## 5. Roles (what each kind of class does)

| Role | Deals with | Hexagonal | Example in this repo |
|---|---|---|---|
| **Interceptor** | Inbound **STOMP frames** (gate) | **in** | `RoomSubscriptionInterceptor` |
| **Controller** | Client **commands** (HTTP or SEND `/app`) | **in** | `FeedStompController`, `FeedController`, `RoomController` |
| **Session event listener** | Spring **session lifecycle** events | **in** | `RoomSessionSubscribeListener`, `RoomSessionDisconnectListener` |
| **Application service** | Use case / domain rules | application | `PostUserFeedItemService`, `RoomPresenceService` |
| **Port event publisher** | App announces “something happened” (in-process) | **out** | `SpringFeedEventPublisher`, `SpringRoomEventPublisher` |
| **STOMP / topic broadcaster** | App event → `/topic` MESSAGE | **out** | `FeedStompEventPublisher`, `RoomStompEventPublisher` |

### Official Spring names (for renaming / reading docs)

| Concept | Spring term |
|---|---|
| Interceptor | `ChannelInterceptor` on client inbound/outbound |
| HTTP upgrade | `HandshakeInterceptor` |
| `/app` handlers | `@Controller` + `@MessageMapping` |
| Subscribe/disconnect notifications | `SessionSubscribeEvent`, `SessionDisconnectEvent`, … |
| Server → topic | `SimpMessagingTemplate.convertAndSend` |

Session events Spring can publish:  
`SessionConnectEvent`, `SessionConnectedEvent`, `SessionSubscribeEvent`, `SessionUnsubscribeEvent`, `SessionDisconnectEvent`, `BrokerAvailabilityEvent`.

---

## 6. Why `@MessageMapping` is not used for CONNECT / SUBSCRIBE / DISCONNECT

Those frames manage the **session and broker subscriptions**, not “run this use case with a JSON body.”

| Intent | Mechanism |
|---|---|
| Business command (feed) | `@MessageMapping` / HTTP |
| Open session / subscribe to topic / leave wire | Interceptor + session event listeners |

`@SubscribeMapping` exists for some `/app` subscribe reply cases; it is **not** how `/topic/rooms/{code}` presence works here.

---

## 7. Hexagonal: in vs out (including “but it’s an `@EventListener`”)

| Question | Inbound | Outbound |
|---|---|---|
| Who starts? | Outside (client / session) | Application (after use case) |
| Adapter calls | Use case / presence port | Broker, DB, … |

- `FeedStompController` — **in** (client SEND).  
- `RoomSessionSubscribeListener` — **in** (session event → `attach`).  
- `FeedStompEventPublisher` — **out** (even though it uses `@EventListener`): it listens to an **app** event, then talks to the **outside** (topic).  
- `@EventListener` ≠ inbound. It only means “react when this event type is published.”

---

## 8. Two outbound hops (feed / room)

```text
Use case
  → *EventPublisher port
  → Spring*EventPublisher     // ApplicationEventPublisher.publishEvent
  → *StompEventPublisher      // @EventListener → convertAndSend(/topic/...)
```

| Hop | Feed | Room |
|---|---|---|
| 1 | `SpringFeedEventPublisher` | `SpringRoomEventPublisher` |
| 2 | `FeedStompEventPublisher` | `RoomStompEventPublisher` |

Use case stays free of `SimpMessagingTemplate`. The second class is the STOMP adapter.

---

## 9. Diagram — feed SEND (real path)

```mermaid
sequenceDiagram
  participant Browser
  participant Inbound as clientInboundChannel
  participant IX as RoomSubscriptionInterceptor
  participant Ctrl as FeedStompController
  participant Svc as PostUserFeedItemService
  participant Hop1 as SpringFeedEventPublisher
  participant Hop2 as FeedStompEventPublisher
  participant Broker as SimpleBroker /topic
  participant Outbound as clientOutboundChannel

  Browser->>Inbound: SEND /app/rooms/ABCD/feed
  Inbound->>IX: preSend
  IX->>IX: member check
  IX-->>Inbound: allow
  Inbound->>Ctrl: @MessageMapping
  Ctrl->>Svc: PostUserFeedItemCommand
  Svc->>Hop1: FeedEventPublisher.publish
  Hop1->>Hop2: FeedRealtimeEvent (app event)
  Hop2->>Broker: convertAndSend /topic/rooms/ABCD
  Broker->>Outbound: MESSAGE FEED_ITEM_ADDED
  Outbound->>Browser: deliver
```

No session listener and no `preReceive` on this path.

---

## 10. Diagram — subscribe (presence)

```mermaid
sequenceDiagram
  participant Browser
  participant Inbound as clientInboundChannel
  participant IX as RoomSubscriptionInterceptor
  participant Broker as SimpleBroker
  participant Spring as StompSubProtocolHandler
  participant L as RoomSessionSubscribeListener
  participant P as RoomPresenceService

  Browser->>Inbound: SUBSCRIBE /topic/rooms/ABCD
  Inbound->>IX: preSend
  IX->>IX: member check + stash roomId/actor
  IX-->>Inbound: allow
  Inbound->>Broker: register subscription
  Spring->>L: SessionSubscribeEvent
  L->>P: attach (online)
```

`SessionSubscribeEvent` is published by Spring (`StompSubProtocolHandler`), not by your code.  
Every matching `@EventListener` gets the event; your listener filters on `/topic/rooms/`.

---

## 11. Diagram — high-level architecture (this project)

```mermaid
flowchart TB
  subgraph outside["Outside"]
    Browser
  end

  subgraph inbound["adapter/in"]
    IX[RoomSubscriptionInterceptor]
    HTTP[RoomController / FeedController]
    WSCtrl[FeedStompController]
    SubL[RoomSessionSubscribeListener]
    DisL[RoomSessionDisconnectListener]
  end

  subgraph app["application"]
    FeedUC[PostUserFeedItemService]
    RoomUC[Join / Leave / Presence / …]
  end

  subgraph outbound["adapter/out/messaging"]
    SpringPub[Spring*EventPublisher]
    StompPub[*StompEventPublisher]
  end

  subgraph platform["platform"]
    WSConfig[WebSocketConfig /ws + SimpleBroker]
  end

  Browser -->|STOMP frames| IX
  IX -->|SEND /app/...| WSCtrl
  IX -->|SUBSCRIBE lifecycle| SubL
  SubL --> RoomUC
  DisL --> RoomUC
  HTTP --> RoomUC
  HTTP --> FeedUC
  WSCtrl --> FeedUC
  FeedUC --> SpringPub
  RoomUC --> SpringPub
  SpringPub -->|app event| StompPub
  StompPub -->|/topic/rooms/code| WSConfig
  WSConfig -->|MESSAGE| Browser
```

---

## 12. One-page cheat sheet

| Term | One line |
|---|---|
| **`/app`** | Commands into controllers |
| **`/topic`** | Shared broadcast + subscriptions |
| **SEND** | Client → server command frame |
| **MESSAGE** | Server → client delivery |
| **Channel** | Spring message pipe (inbound/outbound) |
| **Interceptor** | Gate on inbound STOMP frames (`preSend`) |
| **Controller** | Inbound command adapter |
| **Session listener** | Inbound presence on subscribe/disconnect |
| **Service** | Use case |
| **Spring*EventPublisher** | Port → in-process app event |
| **\*StompEventPublisher** | App event → STOMP topic (outbound) |
| **preSend / postSend** | Before/after message enters a channel |
| **preReceive / postReceive** | Pollable pull path — not used for our STOMP inbound feed |

---

## 13. Suggested clearer names (optional later)

| Current | Clearer |
|---|---|
| `RoomSubscriptionInterceptor` | `RoomInboundChannelInterceptor` |
| `RoomSessionSubscribeListener` + Disconnect | one `RoomSessionEventListener` |
| `*StompEventPublisher` | `*TopicBroadcaster` |
| `Spring*EventPublisher` | `*ApplicationEventBridge` |

Behavior is fine today; renames are for teaching clarity only.
