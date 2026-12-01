# Bluff

Language for the Bluff multiplayer card game platform (lobby, accounts, access).

## Language

**User**:
A person with an account who can sign in and act in the system.
_Avoid_: Account (when you mean the person), player (when you mean the global identity)

**Room**:
A lobby space people enter before or during a game, identified by a **Room code**.
_Avoid_: Lobby (UI term), table

**Room code**:
The public identifier of a **Room** used for display and joining context.
_Avoid_: Room name, title

**Permission**:
A named capability (for example `LOCK_ROOM`) granted through **Role** assignments.
_Avoid_: Spring `ROLE_*` as the product vocabulary

**Role**:
A named grant set in the permission catalog. May be global (**Global role**) or used as a **Room membership role**.
_Avoid_: Authority (Spring term) as the domain word

**Global role**:
A **Role** assigned to a **User** for the whole system (for example `USER`, `SUPER_ADMIN`).

**Room membership role**:
A **Role** a **User** holds only inside a specific **Room** (for example `PLAYER`, `ROOM_ADMIN`, `SPECTATOR`).
