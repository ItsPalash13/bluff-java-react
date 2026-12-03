# Authentication module — what calls what

Call graph for `com.palashvishwas.games.spring_bluff.auth.authentication`.

Dependencies point **inward**: adapters → application. There is no domain package; authentication orchestrates identity via the **user** module and Spring Security.

---

## Package map

| Layer | Package | Role |
|---|---|---|
| Application (in) | `application.port.in` | `SignUpUseCase`, `SessionUseCase` |
| Application (out) | `application.port.out` | `PasswordHasher` |
| Application | `application.service` | Use-case implementations |
| Application | `application.command` / `result` | `SignUpCommand`, `SessionView` |
| Adapter (in / web) | `adapter.in.web` | REST entry (`AuthController`) |
| Adapter (in / security) | `adapter.in.security` | Login / logout / user details hooks |
| Adapter (out) | `adapter.out.security` | `SpringPasswordHasher` → `PasswordEncoder` |

Platform wiring lives outside this module: `platform.security.SecurityConfig` plugs auth handlers into the filter chain.

---

## HTTP / security entry points

| Endpoint | Handler | Calls |
|---|---|---|
| `POST /api/auth/signup` | `AuthController.signup` | `SignUpUseCase` |
| `GET /api/auth/session` | `AuthController.session` | `SessionUseCase` |
| `POST /api/auth/login` | Spring form login → `CustomUserDetailsService`, then `SuccessHandler` / `FailureHandler` | `UserQuery`, `SessionUseCase` |
| `POST /api/auth/logout` | Spring logout → `LogoutHandler` | (JSON only; no app ports) |

```text
Client
  ├─ POST /api/auth/signup  → AuthController → SignUpUseCase
  ├─ GET  /api/auth/session → AuthController → SessionUseCase
  ├─ POST /api/auth/login   → SecurityFilterChain
  │                            ├─ CustomUserDetailsService → user.UserQuery
  │                            ├─ SuccessHandler → SessionUseCase
  │                            └─ FailureHandler → HTTP 401 JSON
  └─ POST /api/auth/logout  → LogoutHandler → HTTP 200 JSON
```

```mermaid
flowchart LR
  subgraph inbound["auth inbound adapters"]
    AuthController
    CustomUserDetailsService
    SuccessHandler
    FailureHandler
    LogoutHandler
  end

  subgraph ports["auth.port.in"]
    SignUpUseCase
    SessionUseCase
  end

  AuthController -->|signUp| SignUpUseCase
  AuthController -->|session| SessionUseCase
  SuccessHandler -->|session| SessionUseCase
  CustomUserDetailsService -->|findCredentialsByEmail| UserQuery
```

---

## Sign up flow

```text
AuthController.signup(RegisterRequest)
  ├─ new SignUpCommand(name, email, password)
  ├─ SignUpUseCase.signUp(command)
  │    └─ SignUpService
  │         ├─ validate name / email / password
  │         ├─ UserQuery.existsByEmail(email)              user.port.in
  │         ├─ PasswordHasher.hash(password)               authentication.port.out
  │         │    └─ SpringPasswordHasher
  │         │         └─ PasswordEncoder.encode            platform bean
  │         ├─ CreateUserUseCase.create(CreateUserCommand) user.port.in
  │         │    → UserView
  │         └─ AssignGlobalRoleUseCase.assign(USER)        authorization.port.in
  └─ AuthMapper.toRegisterResponse(UserView)
       → RegisterResponse
```

```mermaid
sequenceDiagram
  participant HTTP as AuthController
  participant Port as SignUpUseCase
  participant Svc as SignUpService
  participant UQ as user.UserQuery
  participant Hash as PasswordHasher
  participant CU as user.CreateUserUseCase
  participant Map as AuthMapper

  HTTP->>Port: signUp(SignUpCommand)
  Port->>Svc: signUp(...)
  Svc->>UQ: existsByEmail(email)
  Svc->>Hash: hash(password)
  Svc->>CU: create(CreateUserCommand)
  CU-->>Svc: UserView
  Svc-->>HTTP: UserView
  HTTP->>Map: toRegisterResponse(UserView)
  Map-->>HTTP: RegisterResponse
```

---

## Session flow

```text
AuthController.session(Authentication)
  └─ SessionUseCase.session(email)
       └─ SessionService
            └─ UserQuery.findByEmail(email)   user.port.in
                 → SessionView(UserView)
  └─ AuthMapper.toSessionResponse(SessionView)
       → SessionResponse
```

Also used after login:

```text
SuccessHandler.onAuthenticationSuccess(...)
  └─ SessionUseCase.session(authentication.getName())
       └─ SessionService → UserQuery.findByEmail
  → writes {"authenticated":true}
```

---

## Login flow (Spring Security)

Wired by `platform.security.SecurityConfig` (`loginProcessingUrl=/api/auth/login`).

```text
POST /api/auth/login
  └─ Spring Security form login
       ├─ CustomUserDetailsService.loadUserByUsername(email)
       │    └─ UserQuery.findCredentialsByEmail(email)   user.port.in
       │         → UserDetails (email + passwordHash + ROLE_USER)
       ├─ PasswordEncoder matches submitted password
       ├─ success → SuccessHandler → SessionUseCase.session
       └─ failure → FailureHandler → 401 JSON
```

```mermaid
sequenceDiagram
  participant Client
  participant Sec as SecurityFilterChain
  participant UDS as CustomUserDetailsService
  participant UQ as user.UserQuery
  participant OK as SuccessHandler
  participant Sess as SessionUseCase

  Client->>Sec: POST /api/auth/login
  Sec->>UDS: loadUserByUsername(email)
  UDS->>UQ: findCredentialsByEmail(email)
  UQ-->>UDS: UserCredentials
  Sec->>OK: onAuthenticationSuccess
  OK->>Sess: session(email)
```

---

## Outbound wiring

| Port | Implementation | Calls |
|---|---|---|
| `PasswordHasher` | `SpringPasswordHasher` | `PasswordEncoder.encode` (`BCryptPasswordEncoder` from `SecurityConfig`) |

Cross-module outbound (user inbound ports used as dependencies):

| Auth caller | User port | Method |
|---|---|---|
| `SignUpService` | `UserQuery` | `existsByEmail` |
| `SignUpService` | `CreateUserUseCase` | `create` |
| `SessionService` | `UserQuery` | `findByEmail` |
| `CustomUserDetailsService` | `UserQuery` | `findCredentialsByEmail` |

---

## Class → called by

| Class | Called by |
|---|---|
| `AuthController` | HTTP client (`/api/auth/signup`, `/api/auth/session`) |
| `SignUpUseCase` | `AuthController` |
| `SessionUseCase` | `AuthController`, `SuccessHandler` |
| `SignUpService` | Spring DI as `SignUpUseCase` |
| `SessionService` | Spring DI as `SessionUseCase` |
| `PasswordHasher` | `SignUpService` |
| `SpringPasswordHasher` | Spring DI as `PasswordHasher` |
| `AuthMapper` | `AuthController` |
| `CustomUserDetailsService` | Spring Security `UserDetailsService` |
| `SuccessHandler` | `SecurityConfig` form-login success |
| `FailureHandler` | `SecurityConfig` form-login failure |
| `LogoutHandler` | `SecurityConfig` logout success |
| `SignUpCommand` | `AuthController` → `SignUpService` |
| `SessionView` | `SessionService` → `AuthMapper` / discarded in `SuccessHandler` |
| `RegisterRequest` / `RegisterResponse` | `AuthController` |
| `SessionResponse` | `AuthController` |

---

## Flow summary

1. **Sign up** — `AuthController` → `SignUpService` hashes password, checks/creates user via user ports, maps `UserView` to `RegisterResponse`.
2. **Login** — Spring Security → `CustomUserDetailsService` loads credentials from user → success/failure handlers.
3. **Session** — `AuthController` (or login `SuccessHandler`) → `SessionService` → `UserQuery.findByEmail`.
4. **Logout** — `LogoutHandler` returns unauthenticated JSON only.
