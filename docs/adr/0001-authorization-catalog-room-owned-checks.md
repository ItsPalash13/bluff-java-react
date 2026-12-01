# Authorization is catalog-only; room owns membership checks

Room-scoped access used to flow through `AuthorizationChecker.hasInRoom` and a `RoomMembershipPort`, which pulled room knowledge into authorization and created a module cycle. We decided authorization only answers “given this user and optional role codes, is this permission granted?” from the DB catalog. The room module resolves membership and calls that API (via `RoomPermissionService`), with optional `@PreAuthorize("@roomSecurity…")` at the HTTP edge. Flyway stays deferred; H2 `ddl-auto=update` remains for now.
