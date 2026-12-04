# Chat inbound adapters (same use case)

Full STOMP terminology and diagrams: [platform messaging STOMP guide](../../platform/messaging/docs/stomp-guide.md).

Both adapters call `SendChatMessageUseCase` / `SendChatMessageService`. Fan-out: `ChatEventPublisher` → `SpringChatEventPublisher` → `ChatStompEventPublisher` → `/topic/rooms/{code}`.

| Adapter | Entry | Auth |
|---|---|---|
| **STOMP (preferred UI)** | `ChatStompController` (`adapter.in.ws`) `@MessageMapping("/rooms/{roomCode}/chat")` → client SEND `/app/rooms/{code}/chat` | CONNECT actor + interceptor SEND membership gate + use-case membership |
| **HTTP (educational)** | `ChatController` (`adapter.in.web`) `POST /api/rooms/{roomCode}/chat` | `@PreAuthorize canPostChat` + use-case membership |

| Outbound | Package | Role |
|---|---|---|
| `SpringChatEventPublisher` | `adapter.out.messaging` | Port → Spring application event |
| `ChatStompEventPublisher` | `adapter.out.messaging` | App event → STOMP fan-out |
