# User module — what calls what

Call graph for `com.palashvishwas.games.spring_bluff.identity.user`.

Dependencies point **inward**: adapters → application → domain.

---

## Package map

| Layer | Package | Role |
|---|---|---|
| Domain | `domain.model` | `User` entity (register / restore / email normalize) |
| Application (in) | `application.port.in` | Capabilities other modules may call |
| Application (out) | `application.port.out` | Persistence contract owned by application |
| Application | `application.service` | Use-case implementations |
| Application | `application.command` / `result` | Inputs and outputs of use cases |
| Adapter (out) | `adapter.out.persistence` | JPA implementation of `UserRepository` |

There is **no inbound web adapter** in this module. HTTP and security enter through the **auth** module, which depends on user inbound ports only.

---

## Who calls into user (cross-module)

External callers use only `CreateUserUseCase` and `UserQuery`.

```text
auth.SignUpService
  ├─ UserQuery.existsByEmail(email)
  └─ CreateUserUseCase.create(CreateUserCommand)

auth.SessionService
  └─ UserQuery.findByEmail(email)

auth.CustomUserDetailsService
  └─ UserQuery.findCredentialsByEmail(username)
```

```mermaid
flowchart LR
  subgraph auth["auth module"]
    SignUpService
    SessionService
    CustomUserDetailsService
  end

  subgraph user_in["user.port.in"]
    CreateUserUseCase
    UserQuery
  end

  SignUpService -->|existsByEmail| UserQuery
  SignUpService -->|create| CreateUserUseCase
  SessionService -->|findByEmail| UserQuery
  CustomUserDetailsService -->|findCredentialsByEmail| UserQuery
```

---

## Inside user — create user

```text
CreateUserUseCase  (port.in)
  └─ CreateUserService.create(CreateUserCommand)
       ├─ User.register(email, passwordHash, name)     domain
       ├─ UserRepository.existsByEmail(email)          port.out
       │    └─ UserPersistenceAdapter
       │         └─ SpringDataUserRepository.existsByEmail
       └─ UserRepository.save(user)                    port.out
            └─ UserPersistenceAdapter
                 ├─ UserMapper.toEntity(user)
                 ├─ SpringDataUserRepository.save(entity)
                 └─ UserMapper.toDomain(savedEntity)
            → UserView.from(savedUser)
```

```mermaid
sequenceDiagram
  participant Auth as auth.SignUpService
  participant Port as CreateUserUseCase
  participant Svc as CreateUserService
  participant Dom as User
  participant Repo as UserRepository
  participant Adapter as UserPersistenceAdapter
  participant JPA as SpringDataUserRepository

  Auth->>Port: create(CreateUserCommand)
  Port->>Svc: create(...)
  Svc->>Dom: User.register(...)
  Svc->>Repo: existsByEmail(email)
  Repo->>Adapter: existsByEmail
  Adapter->>JPA: existsByEmail
  Svc->>Repo: save(user)
  Repo->>Adapter: save
  Adapter->>Adapter: UserMapper.toEntity
  Adapter->>JPA: save(entity)
  Adapter->>Adapter: UserMapper.toDomain
  Svc-->>Auth: UserView
```

---

## Inside user — queries

`UserQuery` is implemented by `UserQueryService`.

| Method | Calls |
|---|---|
| `existsByEmail` | `User.normalizeEmail` → `UserRepository.existsByEmail` |
| `findByEmail` | `User.normalizeEmail` → `UserRepository.findByEmail` → `UserView.from` |
| `findCredentialsByEmail` | `User.normalizeEmail` → `UserRepository.findByEmail` → `UserCredentials(...)` |

```text
UserQuery  (port.in)
  └─ UserQueryService
       ├─ User.normalizeEmail(email)                   domain
       └─ UserRepository                               port.out
            └─ UserPersistenceAdapter
                 ├─ existsByEmail → SpringDataUserRepository.existsByEmail
                 └─ findByEmail
                      ├─ SpringDataUserRepository.findByEmail
                      └─ UserMapper.toDomain(entity)
```

```mermaid
flowchart TB
  UserQuery --> UserQueryService
  UserQueryService -->|normalizeEmail| User
  UserQueryService --> UserRepository
  UserRepository --> UserPersistenceAdapter
  UserPersistenceAdapter --> SpringDataUserRepository
  UserPersistenceAdapter --> UserMapper
  UserMapper -->|toDomain / toEntity| UserJpaEntity
  UserMapper -->|toDomain| User
```

---

## Persistence wiring

| Class | Implements / extends | Calls |
|---|---|---|
| `UserPersistenceAdapter` | `UserRepository` | `SpringDataUserRepository`, `UserMapper` |
| `SpringDataUserRepository` | `JpaRepository<UserJpaEntity, Long>` | DB (`users` table) |
| `UserMapper` | — | `User` ↔ `UserJpaEntity` |
| `UserJpaEntity` | JPA `@Entity` | — |

---

## Class → called by

| Class | Called by |
|---|---|
| `CreateUserUseCase` | `auth.SignUpService` |
| `UserQuery` | `auth.SignUpService`, `auth.SessionService`, `auth.CustomUserDetailsService` |
| `CreateUserService` | Spring DI as `CreateUserUseCase` |
| `UserQueryService` | Spring DI as `UserQuery` |
| `UserRepository` | `CreateUserService`, `UserQueryService` |
| `UserPersistenceAdapter` | Spring DI as `UserRepository` |
| `SpringDataUserRepository` | `UserPersistenceAdapter` |
| `UserMapper` | `UserPersistenceAdapter` |
| `User` | `CreateUserService`, `UserQueryService`, `UserMapper`, `UserView` |
| `CreateUserCommand` | `auth.SignUpService` → `CreateUserService` |
| `UserView` | returned to auth; mapped by `auth.AuthMapper` |
| `UserCredentials` | `auth.CustomUserDetailsService` |

---

## Flow summary

1. **Sign up** — auth hashes password, checks email via `UserQuery`, then creates via `CreateUserUseCase`.
2. **Login** — Spring Security → `CustomUserDetailsService` → `UserQuery.findCredentialsByEmail`.
3. **Session** — auth `SessionService` → `UserQuery.findByEmail` → wraps `UserView` in `SessionView`.
