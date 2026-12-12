# Multiplayer game state sync during client-side animations

Problem / solution note for Bluff (Spring Boot + WebSockets).  
Related: [fault-tolerant WebSockets](../messaging/docs/fault-tolerant-websockets.md),
[deployment and scaling](../deployment-and-scaling.md).

---

## Problem statement

### Context

I am building a real-time, turn-based multiplayer card game using Spring Boot and WebSockets.

The backend is authoritative and manages the GAME STATE, player turns, moves, challenges, timers and game lifecycle.

### 1. The core problem

Whenever a player performs an action, such as PLAYING CARDS or CHALLENGING, the backend processes the action and broadcasts an event to all players.

The frontend receives this event and plays an animation to visually represent what happened.

For example:

- A player places three cards on the PILE.
- All players receive the MOVE event.
- All clients animate the three cards being placed on the PILE.
- Once the animation finishes, the game should proceed to the NEXT TURN.

The problem is that the backend and frontend operate at different speeds.

The backend might be ready to process the next turn while some clients are still playing animations.

### 2. Synchronization challenges

During this transition period, several things can happen:

1. **Different animation completion times:** Different clients may finish rendering the same event at different times due to device performance, network latency or rendering delays.

2. **Missing acknowledgements:** A client might finish its animation but fail to send an acknowledgement because of a network interruption.

3. **Player disconnection:** A player might disconnect while the animation is playing.

4. **Player departure:** A player might voluntarily leave the ROOM during the transition.

5. **Player reconnection:** A disconnected player might reconnect while the game is transitioning.

6. **Concurrent events:** A player departure, timeout, acknowledgement or other game event might arrive while the backend is waiting for the transition to complete.

7. **Stale events:** A client might send an acknowledgement for an older MOVE or CHALLENGE after the game has already progressed.

### 3. The central question

How should a multiplayer game coordinate the transition between gameplay states when the backend must maintain authoritative game progression, but frontend clients need time to visually present game events?

More specifically:

- How should the backend determine when to advance to the next GAME STATE?
- Should progression depend on all clients acknowledging animation completion?
- What happens when one or more clients never acknowledge?
- How should player departures and disconnections affect synchronization?
- How should concurrent events be handled during a transition?
- How should late or duplicate acknowledgements be handled?
- How can clients that miss events or reconnect recover the correct GAME STATE?

### 4. Desired outcome

The system should ensure:

- No client can independently control authoritative GAME STATE.
- One slow or disconnected client cannot indefinitely block gameplay.
- Player departures and other lifecycle events remain valid during transitions.
- Events are processed consistently without duplicate state transitions.
- Clients eventually converge on the same authoritative GAME STATE.
- Animations provide a coherent multiplayer experience without compromising game correctness.

In essence: coordinate asynchronous client-side presentation with authoritative server-side state transitions in a real-time multiplayer turn-based game.

---

## Solutions

Two approaches. Both keep the server authoritative; they differ on whether **presentation completion** can influence **when the next action is allowed**.

### Solution A — Authoritative server clocks (no animation acks)

Server advances GAME STATE on validated commands and **server timers** only. Clients never ack animations for authority.

```text
Server:  PLAY → commit state N+1 → (optional) actionAllowedAt = now + fixed delay
         publish event { revision, ... }
Client:  recv → queue animation → play locally
         enable controls when queue empty AND snapshot says it is my turn
```

**Mechanics**

- Monotonic `gameRevision` (or event seq) on every game event; clients ignore stale revisions.
- On reconnect / missed events: `GET` game snapshot + set `lastSeen` revision.
- Leave, disconnect, timeout, abort: always processed under the per-room **game lock**; never wait for anims.
- Optional **fixed** `PRESENTATION_MS` after a move before accepting the *next* play (same budget for everyone). Not per-client.
- Late/duplicate animation acks: not used (or ignored if sent for UX metrics only).

| Prefer | Cost |
|---|---|
| Correctness and liveness: one slow/dead client cannot stall the table | Clients can be mid-animation while the next turn is already legal; the table can look “ahead” on fast devices |
| Simple concurrency: no ack barrier, no missing-ack protocol | Needs a good client event queue (and snap-jump if far behind) so UX stays coherent |
| Leave / disconnect / timeout stay valid during “transitions” | Pure spectacle sync across all screens is weaker without a fixed delay |
| Easy recovery: revision + HTTP snapshot | Designers must accept presentation lag as client-local |

**Fits desired outcome:** yes for authority, non-blocking, lifecycle, convergence. Animations are a **replay of committed history**, not a distributed commit.

---

### Solution B — Wait for client animation acknowledgements

Server commits the move, then enters a **presentation barrier**: it does not advance to the next actionable turn until acknowledgements arrive (all clients, or a quorum), or a barrier timeout fires.

```text
Server:  PLAY → commit → wait for ACK(revision) from clients (or timeout T)
         then allow next turn / emit NEXT_TURN
Client:  anim done → send ACK(gameId, revision)
```

**Mechanics**

- Ack keyed by `(gameId, revision)`; ignore acks for old revisions or duplicates.
- Missing ack → after timeout T, proceed anyway (required to avoid permanent stall).
- Disconnect / leave during barrier: drop that client from the ack set (or count as done) so they do not block forever; still apply membership rules under game lock.
- Concurrent events during barrier: serialize under game lock; define whether leave resolves immediately while barrier is open (recommended: yes).

| Prefer | Cost |
|---|---|
| Stronger shared “beat”: more players see the same anim finish before the next turn feels open | Protocol complexity: acks, timeouts, stale/duplicate acks, disconnect mid-barrier |
| Feels fair when everyone’s device is healthy and online | One slow or flaky client delays everyone until T (or stalls if T is too large / missing) |
| Can tune quorum (e.g. acks from seated online players only) | Risk of treating presentation as authority if barrier logic is wrong |
| | Reconnect during barrier needs clear rules (snapshot vs wait for same revision ack) |

**Fits desired outcome:** partially — only if barrier timeout and leave rules are strict. Easy to violate “cannot indefinitely block” if acks are required without a hard T.

---

## Decision (Bluff)

**Prefer Solution A** for Bluff.

- Authority stays on the server (commands + timers + game lock).
- Optional short **fixed server presentation delay** if turns feel too abrupt — still Solution A, not acks.
- Clients: ordered event queue by revision; catch-up via `GET /api/rooms/{code}/game`.
- Do **not** implement Solution B ack barriers unless product explicitly wants synchronized spectacle and accepts the cost.

---

## Quick comparison

| | Solution A — server clocks | Solution B — animation acks |
|---|---|---|
| Who advances the turn? | Server (rules + timers) | Server after acks or ack-timeout |
| Slow client | Does not block | Delays others until T |
| Missing ack | N/A | Must timeout |
| Leave / disconnect | Immediate under game lock | Must remove from barrier set + still apply rules |
| Stale ack / event | Ignore by revision | Ignore by revision; barrier must not double-advance |
| Recovery | Snapshot + revision | Snapshot + revision + barrier state |

---

## Related implementation notes (when play lands)

- Mutate game only inside `withGameLock(roomCode)`; publish STOMP **after** unlock.
- Never hold the game lock while taking a room lock.
- Presentation delay (if any) is `actionAllowedAt` on the server — reject early plays; do not reject leave/timeout.
