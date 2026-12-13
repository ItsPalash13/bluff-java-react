# Feed inbound adapters (same use case)

Full STOMP terminology and diagrams: [platform messaging STOMP guide](../../platform/messaging/docs/stomp-guide.md).

Both adapters call `PostUserFeedItemUseCase` / `PostUserFeedItemService`. Fan-out: `FeedEventPublisher` → `SpringFeedEventPublisher` → `FeedStompEventPublisher` → `/topic/rooms/{code}`.

| Adapter | Entry | Auth |
|---|---|---|
| **STOMP (preferred UI)** | `FeedStompController` `@MessageMapping("/rooms/{roomCode}/feed")` → client SEND `/app/rooms/{code}/feed` | CONNECT actor + interceptor SEND membership gate + use-case membership |
| **HTTP (educational)** | `FeedController` `POST /api/rooms/{roomCode}/feed` | `@PreAuthorize canPostFeed` + use-case membership |

| Outbound | Package | Role |
|---|---|---|
| `SpringFeedEventPublisher` | `adapter.out.messaging` | Port → Spring application event |
| `FeedStompEventPublisher` | `adapter.out.messaging` | App event → STOMP fan-out |

Event types: `FEED_ITEM_ADDED` (user), `FEED_SYSTEM_ITEM` (server notices).
