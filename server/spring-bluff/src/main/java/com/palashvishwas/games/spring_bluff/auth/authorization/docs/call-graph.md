# Authorization module — what calls what

Call graph for `com.palashvishwas.games.spring_bluff.auth.authorization`.

Catalog-only: no room ids, no membership lookups.

---

## Package map

| Layer | Package | Role |
|---|---|---|
| Domain | `domain` | `PermissionCodes`, `RoleCodes`, `RoleScope` |
| Application (in) | `application.port.in` | `AuthorizationChecker`, `AssignGlobalRoleUseCase` |
| Application (out) | `application.port.out` | `RoleCatalog` |
| Application | `application.service` | Checker + assign implementations |
| Adapter (out) | `adapter.out.persistence` | roles / permissions / grants / user_roles + seeder |

---

## Who calls into authorization

```text
authentication.SignUpService
  └─ AssignGlobalRoleUseCase.assign(userId, USER)

room.RoomPermissionService
  └─ AuthorizationChecker.hasGlobal / hasPermission(userId, contextualRole, permission)
```

---

## Checker flow

```text
AuthorizationChecker
  └─ AuthorizationCheckerService
       └─ RoleCatalog
            ├─ globalPermissionCodesForUser(userId)
            └─ permissionCodesForRole(contextualRoleCode)   // optional
```

Callers that need room membership must resolve the role themselves (see `room.RoomPermissionService`).

---

## Persistence

| Table | Used by |
|---|---|
| `roles` | catalog + seeder |
| `permissions` | catalog + seeder |
| `role_permissions` | grants |
| `user_roles` | global assignments |
