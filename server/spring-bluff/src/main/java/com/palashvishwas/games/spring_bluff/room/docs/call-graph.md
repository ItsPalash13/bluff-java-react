# Room module — what calls what

Call graph for `com.palashvishwas.games.spring_bluff.room`.

---

## Package map

| Layer | Package | Role |
|---|---|---|
| Domain | `domain.model` | `Room`, `RoomMember`, roles/status |
| Application | `application.service` | use cases + `RoomPermissionService` |
| Adapter (in / web) | `adapter.in.web` | `RoomController` |
| Adapter (in / ws) | `adapter.in.ws` | STOMP presence + push — see [websocket.md](./websocket.md) |
| Adapter (in / security) | `adapter.in.security` | `RoomSecurity` for `@PreAuthorize` |
| Adapter (out) | `adapter.out.*` | memory / persistence / redis + messaging |

---

## HTTP + method security

```text
RoomController
  @PreAuthorize("@roomSecurity.can…(authentication, #roomId?)")
  └─ RoomSecurity → RoomPermissionService
       ├─ membership via RoomMemberRepository
       └─ AuthorizationChecker (catalog only)
  └─ *UseCase services (same RoomPermissionService checks again)
```

---

## Cross-module

```text
room → authorization.AuthorizationChecker / PermissionCodes
room → user.UserQuery (CurrentUserResolver)
authorization does NOT → room
```
