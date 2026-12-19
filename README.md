# Bluff

Real-time multiplayer card game. Players gather in a **Room**, get dealt a hand, and try to empty it by claiming ranks — truthfully or as a bluff — while others can call **Open**.

This repo is a monorepo:

- `client/react-bluff` — React + Vite UI
- `server/spring-bluff` — Spring Boot API and game server

Product language lives in [GLOSSARY.md](GLOSSARY.md).

## Features

<img width="1600" height="738" alt="WhatsApp Image 2026-12-19 at 11 05 08" src="https://github.com/user-attachments/assets/fac8042b-e58d-4990-984e-ccc603333fde" />


- **Guest or account play** — Join as an anonymous visitor with a name and avatar, or sign up and keep a list of your rooms.
- **Shareable rooms** — Create a table, copy a 6-character room code or invite link, and join as a player or spectator. Up to 4 players per table.
- **Host controls** — Lock the table, remove members, pick hand size, and deal when everyone is online.
- **Real-time Bluff** — Declare a rank, cover, pass, or Open a suspected bluff. 30-second turns, private hands, live presence.
- **Finish order** — Empty your hand, survive the last play, and climb the podium. Lead shortcut when you open a round with at most 4 cards of one rank.
- **Reconnect** — Dropped players get a 30-second grace window to return before they are removed.
- **Themes and table feel** — Pixel-art or classic look, music, sound effects, fullscreen, and a phone-friendly table.

## How to play

1. Create or join a room. Wait until 2–4 players are seated and online.
2. The host picks a hand size and deals. Allowed sizes are 7, multiples of 13 that fit, or `floor(52 / players)`.
3. The lead selects 1–4 cards, taps **Bluff**, and names a rank.
4. The next player **covers** with 1–4 cards, **Passes**, or **Opens** the last play.
5. A caught bluff takes the pile. An honest play makes the challenger take the pile.
6. Emptying your hand does not finish you immediately. You stay pending until that last play is covered, flushed, or an honest challenge.
7. If the lead opens a new round holding at most 4 cards of one rank, they become a Winner without playing.
8. The game ends when fewer than two players remain. Finish order is the Winner list.

Hands stay private. The public table shows card counts, pile size, whose turn it is, and the declared rank.

## Tech stack

| Layer | Tech |
|---|---|
| Client | React 19, TypeScript, Vite 8, React Router 7, MUI, STOMP.js |
| Server | Java 25, Spring Boot 4.2, Spring MVC, Spring Security, Spring WebSocket/STOMP, JPA |
| Accounts | SQLite by default (`./data/bluff.db`); H2 for tests |
| Rooms | `memory` (default), `persistence` (JPA), or `redis` |
| Games | In-memory |
| Realtime | STOMP over WebSocket at `/ws`, in-JVM SimpleBroker |

The browser talks REST for commands and STOMP for live room and game events.

## Architecture

The backend is a modular monolith using **Clean Architecture**, **Onion Architecture**, **Sliced Onion**, and **DDD**.

- **Package by feature:** `identity`, `auth`, `room`, `game`, `feed`, `cards`, `platform`
- **Each module is an onion:** `domain` → `application` (use cases, ports) → `adapter` (HTTP, STOMP, persistence)
- **Dependency rule:** domain is plain Java; Spring, JPA, Redis, and Security stay in adapters
- **DDD:** aggregates (`Room`, `Game`, `User`), value objects (`Actor`, `Hand`, `Card`), domain services (`DeckDomainService`), and state machines for room, game, and round
- **Ports and adapters:** repositories, timers, hashing, and event publishing are replaceable
- **Module contracts:** authorization is catalog-only; the room module owns membership checks; game listens to room events instead of room calling game internals

```text
spring_bluff/
├── identity/     Actor, User, anonymous visitor
├── auth/         authentication + authorization catalog
├── room/         lobby, membership, presence
├── game/         deal, play, pass, challenge, timers
├── feed/         room messages and system notices
├── cards/        Card, Deck, shuffle/deal
└── platform/     security, STOMP, CORS, health, exceptions
```

HTTP is the command path. WebSocket carries presence and fan-out. Membership commands stay on REST.

Identity is an **Actor**: a registered **User** or an **anonymous visitor**. User 42 and anonymous 42 never collide, because membership stores actor type plus actor id.

## Getting started

### Requirements

- Java 25
- Node.js (for the Vite client)
- Maven wrapper is included (`mvnw` / `mvnw.cmd`)

### 1. Start the server

```bash
cd server/spring-bluff
./mvnw spring-boot:run
```

On Windows:

```powershell
cd server/spring-bluff
.\mvnw.cmd spring-boot:run
```

The API listens on port `8080`. Health check: `GET http://localhost:8080/api/health`.

Default local settings (`application.properties`):

- SQLite profile
- `bluff.identity.mode=OPTIONAL`
- `bluff.room.store=memory`
- bind on all interfaces so phones on the LAN can connect

### 2. Start the client

```bash
cd client/react-bluff
cp .env.example .env
npm install
npm run dev
```

Open [http://localhost:5173](http://localhost:5173).

Keep `VITE_IDENTITY_MODE` in sync with `bluff.identity.mode`.

For LAN play from a phone:

1. Set `VITE_BIND_ALL=true` in the client env so Vite listens on `0.0.0.0`.
2. Leave `VITE_API_BASE_URL` unset so the client uses the page hostname on port 8080.
3. Open `http://<your-lan-ip>:5173` from the phone.

## Configuration

### Server

| Key | Default | Meaning |
|---|---|---|
| `bluff.identity.mode` | `OPTIONAL` in `application.properties` | `AUTHENTICATED`, `ANONYMOUS`, or `OPTIONAL` |
| `bluff.room.store` | `memory` | `memory`, `persistence`, or `redis` |
| `bluff.room.idle-ttl` | `15m` | Close idle rooms after this much inactivity |
| `bluff.bind-all` | `true` | Listen on all interfaces |
| `bluff.cors.allowed-origin-patterns` | localhost Vite origins | Override with `BLUFF_CORS_ALLOWED_ORIGIN_PATTERNS` |

Identity modes:

- `AUTHENTICATED` — login required
- `ANONYMOUS` — no signup/login; every visitor is anonymous
- `OPTIONAL` — both

### Client

See [`client/react-bluff/.env.example`](client/react-bluff/.env.example).

| Key | Meaning |
|---|---|
| `VITE_API_BASE_URL` | API origin. Unset uses the page hostname on port 8080. |
| `VITE_WS_URL` | WebSocket URL. Unset derives `ws(s)://…/ws` from the API origin. |
| `VITE_IDENTITY_MODE` | Must match the server identity mode. |
| `VITE_BIND_ALL` | `true` makes the Vite dev server listen on `0.0.0.0`. |

## API and realtime

Public room identity is the **Room code**, not the numeric id.

**Auth**

- `POST /api/auth/signup`
- `POST /api/auth/login`
- `GET /api/auth/session`
- `POST /api/auth/logout`
- `GET /api/actor/me`

**Rooms** (`/api/rooms`)

- create, list, get
- join, spectate, leave, profile
- lock, unlock, remove-player, delete

**Game** (`/api/rooms/{code}/game`)

- `POST /start`, `/play`, `/pass`, `/challenge`
- `GET /` returns public state plus only the caller’s hand

**Realtime**

- Connect: `/ws`
- Subscribe: `/topic/rooms/{code}`
- Feed send: `/app/rooms/{code}/feed`

Broadcasts carry public snapshots only. Hands are never on the topic.

Auth is session-cookie based. Browser calls use `credentials: 'include'`. Passwords are hashed with BCrypt.

## Tests

Server:

```bash
cd server/spring-bluff
./mvnw test
```

Domain tests (`GameTest`, `ChallengeTest`, `RoomStateTest`, `DeckTest`) run without Spring. Application and flow tests cover join, auth, and game lifecycle.

Client:

```bash
cd client/react-bluff
npm run lint
npm run build
```

## Project docs

- [GLOSSARY.md](GLOSSARY.md) — Actor, Room, Winner, and related terms
- [docs/adr](docs/adr) — identity, authorization, single-node realtime, room feed
- [docs/room-horizontal-scaling.md](docs/room-horizontal-scaling.md) — what still blocks multi-instance
- Server module notes under `server/spring-bluff/src/main/java/.../docs`

## Current limits

- Live play assumes **one server instance**. Presence, grace timers, games, and STOMP fan-out are JVM-local.
- A server restart drops in-progress games.
- Room feed is fan-out only; the server does not keep history. The compose UI is currently hidden in the client.
- Horizontal scaling is documented, not shipped.

## License

No license file is published in this repository yet.
