# PromptLog — Learn Kotlin & Ktor by Building a Real AI Chat Backend (7-Day Plan)

> A hands-on 7-day Kotlin + Ktor learning project that evolves from an in-memory REST API into a production-style backend with MySQL, Gemini AI, Docker Compose, and a browser chat UI.

**Notion Learning Plan Template:**  
👉 [Kotlin 7-Day Learning Plan on Notion](https://coursesmarialove.notion.site/Kotlin-7-Day-Learning-Plan-41d69e0c2e9281fda891d9f06e28d43b)

This repository is both:
1. **A working project** — PromptLog stores conversations, saves messages in MySQL, calls Google Gemini, and serves a browser chat UI.
2. **A guided learning path** — the README walks you through each of the 7 days so you can build it yourself from scratch.

---

## What You Will Build

PromptLog is a conversational backend with these capabilities:

- Store conversations and messages in MySQL.
- Expose a RESTful JSON API.
- Send a prompt to Google Gemini through Ktor Client and save the assistant’s reply.
- Support multi-turn conversations (sending prior context to the model).
- Search conversations and messages with SQL `LIKE`.
- Paginate lists with `limit` and `offset`.
- Return consistent JSON errors via Ktor StatusPages.
- Run locally on Windows or fully in Docker Compose.
- Chat from a lightweight browser UI served at `http://localhost:8080/`.

### Architecture

```text
Browser / curl / PowerShell
        │
        ▼
Ktor Server (Routing + StatusPages + ContentNegotiation)
        │
        ├──► ConversationService ──► MySqlConversationRepository ──► Exposed + HikariCP ──► MySQL
        │
        └──► ChatService ──► ConversationService (save user msg)
                         ──► GeminiLlmClient (Ktor Client CIO) ──► Google Gemini API
                         ──► ConversationService (save assistant msg)
                         ──► ChatResponse
```

---

## Tech Stack

| Area | Choice |
|---|---|
| Language | Kotlin 2.4+ |
| Runtime | JDK 21 |
| Build Tool | **JetBrains Amper** (`module.yaml`, `.\kotlin.bat`) — **not Gradle** |
| Web Framework | Ktor 3.x (Netty) |
| HTTP Client | Ktor Client (CIO) |
| Database | MySQL 8.4 (Docker) |
| ORM / SQL DSL | Exposed 1.6.1 (`org.jetbrains.exposed.v1.*`) |
| Connection Pool | HikariCP |
| Serialization | `kotlinx.serialization` |
| LLM | Google Gemini REST API (`gemini-2.5-flash`) |
| Containerization | Docker + Docker Compose |
| Frontend | Single HTML page served by Ktor at `GET /` |

---

## Why This Plan Works

Instead of learning Kotlin syntax in isolation, each day adds one realistic layer:

- **Day 1**: Kotlin type system, null safety, immutability, interfaces.
- **Day 2**: REST API design, DTOs, JSON serialization, routing.
- **Day 3**: Coroutines with I/O, Exposed DSL, MySQL, Docker basics.
- **Day 4**: External API calls with Ktor Client, suspend functions, LLM integration.
- **Day 5**: Hardening, multi-turn context, SQL search, pagination.
- **Day 6**: Sealed types, centralized error handling, environment config, tests with fakes.
- **Day 7**: Packaging, Docker Compose, secrets hygiene, browser UI.

---

## The 7-Day Roadmap

Use the [Notion template](https://coursesmarialove.notion.site/Kotlin-7-Day-Learning-Plan-41d69e0c2e9281fda891d9f06e28d43b) to track your daily notes. Below is what each day covers and how to build it.

---

### Day 1 — Kotlin Fundamentals: Models, Repository Interface, In-Memory Store

**Goal:** Understand Kotlin classes, interfaces, null safety, and immutable collections.

**Build:**
- `Role` enum (`USER`, `ASSISTANT`, `SYSTEM`) with `@Serializable` and `@SerialName`.
- Domain models:
  - `Message(id, role, content, createdAt)`
  - `Conversation(id, messages, createdAt)`
  - `NewMessage(role, content, createdAt)` — a message that has no ID yet.
- `ConversationRepository` interface with `suspend` functions.
- `InMemoryConversationRepository` using `Mutex` and `AtomicInteger`.

**Kotlin concepts learned:**
- `data class` and `copy()` for immutable updates.
- `List<T>` instead of mutable lists.
- No `!!`; use `?.`, `?:`, `let`, `listOfNotNull`.
- `sealed` thinking starts here: model absence clearly.

**Done when:**
- You can create, list, search, and fetch conversations in memory without any `!!`.

**Why it matters:**
Fixing nullable and mutable state early prevents concurrency bugs later.

---

### Day 2 — Ktor REST API, DTOs, and JSON Serialization

**Goal:** Expose a clean REST API with proper status codes and request/response models.

**Build:**
- Ktor server with `ContentNegotiation { json(...) }`.
- Separate API DTOs from domain models:
  - Requests: `CreateConversationRequest`, `CreateMessageRequest`
  - Responses: `ConversationResponse`, `MessageResponse`, `ErrorResponse`
- Mapping extension functions in `Mappings.kt`:
  - `Conversation.toResponse()`
  - `Message.toResponse()`
  - `CreateMessageRequest.toNewMessage()`
- RESTful routes:
  - `POST /conversations`
  - `GET /conversations`
  - `GET /conversations/{id}`
  - `POST /conversations/{id}/messages`
  - `GET /conversations/{id}/messages`
  - `GET /conversations/search?keyword=...`

**Kotlin/Ktor concepts learned:**
- Extension functions make mapping code clean.
- `@Serializable` and `@SerialName` control JSON shape.
- Route ordering matters: `/search` before `/{id}`.
- HTTP semantics: `201 Created`, `400 Bad Request`, `404 Not Found`.

**Common mistakes to avoid:**
- Don’t reuse persistence models directly as API input.
- Never trust client-provided IDs or timestamps.

**Done when:**
- A client can create a conversation and fetch it back with messages.

---

### Day 3 — MySQL Persistence with Exposed 1.6.1

**Goal:** Replace the in-memory store with MySQL without changing routes or services.

**Build:**
- Docker MySQL container with a named volume.
- `DatabaseFactory` using HikariCP:
  - Reads `DATABASE_URL`, `DATABASE_USER`, `DATABASE_PASSWORD`.
  - Calls `Database.connect(dataSource)`.
  - Calls `SchemaUtils.create(ConversationsTable, MessagesTable)`.
- Exposed 1.6.1 tables (`org.jetbrains.exposed.v1.*`):
  - `ConversationsTable`: `id`, `created_at`
  - `MessagesTable`: `id`, `conversation_id` FK cascade, `role`, `content`, `created_at`
- `MySqlConversationRepository` using `withContext(Dispatchers.IO) { suspendTransaction { ... } }`.

**Kotlin/Exposed concepts learned:**
- `suspend` functions + `Dispatchers.IO` keep blocking JDBC off the event loop.
- Exposed DSL (`selectAll`, `where { ... eq ... }`, `insert`, `limit`, `offset`).
- Type alignment: storing `created_at` as `long` epoch millis avoids `Instant` mismatch issues.
- `insert` vs `insertAndGetId` depending on `Table` vs `IdTable`.

**Start MySQL locally:**

```powershell
docker run -d --name promptlog-mysql `
  -p 3306:3306 `
  -e MYSQL_ROOT_PASSWORD=root `
  -e MYSQL_DATABASE=promptlog `
  -e MYSQL_USER=promptlog `
  -e MYSQL_PASSWORD=promptlog `
  -v promptlog-mysql-data:/var/lib/mysql `
  mysql:8.4
```

**Done when:**
- You create a conversation, restart the server, and `GET /conversations/{id}` still returns the data.

---

### Day 4 — Gemini Integration and `POST /chat`

**Goal:** Call an LLM with Ktor Client, save both the user prompt and the assistant reply.

**Build:**
- `LlmClient` interface:
  ```kotlin
  suspend fun ask(prompt: String): LlmResult
  ```
- `GeminiLlmClient` using Ktor `HttpClient(CIO)` with timeouts and content negotiation.
- Gemini endpoint:
  ```text
  https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=...
  ```
- `ChatService`:
  1. Find or create conversation.
  2. Save user message.
  3. Build history context.
  4. Call `llmClient.ask(...)`.
  5. Save assistant message.
  6. Return `ChatResponse`.
- `POST /chat` route.

**Kotlin/Ktor concepts learned:**
- Ktor Client lifecycle and engine selection (`CIO`).
- Parsing nested JSON responses with `kotlinx.serialization`.
- Using environment variables for secrets (`GEMINI_API_KEY`, `GEMINI_MODEL`).
- One `/chat` request produces exactly two database rows.

**Done when:**
- `POST /chat` returns both the stored user message and the stored assistant message.

---

### Day 5 — Hardening `/chat`, Multi-Turn Context, SQL Search, Pagination

**Goal:** Make the chat useful for real conversations and scalable listing.

**Build:**
- Multi-turn context in `ChatService`:
  - Build a history summary from previous messages.
  - Send it with the new prompt to Gemini.
- Auto-create a conversation when `conversationId` is omitted.
- SQL `LIKE` search in `MySqlConversationRepository`:
  - `searchConversations(keyword)`
  - `searchMessages(conversationId, keyword)`
- Pagination:
  - `limit` and `offset` query parameters on list and search endpoints.

**Kotlin/SQL concepts learned:**
- `.lowerCase() like "%...%"` for case-insensitive filtering.
- Exposed `.limit()` and `.offset()`.
- Designing service functions with optional parameters.

**Done when:**
- Follow-up messages remember context, and search/pagination work with real SQL queries.

---

### Day 6 — Robustness: `LlmResult`, StatusPages, Env Config, Tests

**Goal:** Make failures predictable, keep secrets out of code, and add a real test.

**Build:**
- `sealed interface LlmResult`:
  ```kotlin
  sealed interface LlmResult {
      data class Success(val text: String) : LlmResult
      data class Failure(val reason: String, val cause: Throwable? = null) : LlmResult
  }
  ```
- Exhaustive `when` in `ChatService` with no `else`.
- `StatusPages` mapping:
  - `BadRequestException` → `400`
  - `NotFoundException` → `404`
  - `LlmFailureException` → `502`
  - `Throwable` → `500`
- One JSON error shape:
  ```json
  { "error": "...", "code": "..." }
  ```
- All config via environment variables (`DATABASE_*`, `GEMINI_*`).
- `testApplication` test with:
  - `InMemoryConversationRepository`
  - `FakeLlmClient`
  - No MySQL, no internet needed.

**Kotlin concepts learned:**
- Sealed interfaces let the compiler verify you handled every case.
- Testing against interfaces with fakes keeps unit tests fast and deterministic.
- Extension functions like `ApplicationCall.conversationIdOrBadRequest()` simplify route code.

**Done when:**
- `.\kotlin.bat test` passes without MySQL running.
- A bad API key or LLM failure returns clean JSON `502`, not a stack trace.

---

### Day 7 — Packaging, Docker Compose, Browser UI

**Goal:** Make the project reproducible with one command and usable by a human.

**Build:**
- `Dockerfile` (Temurin 21 JRE runtime).
- `docker-compose.yml` with `mysql` + `api` services and healthcheck.
- `.env.example` and `.gitignore`.
- `README.md` (this file).
- Bonus: `src/ChatPage.kt` serving a browser chat UI at `GET /`.

**Kotlin/Ktor/Docker concepts learned:**
- Service names (`mysql`) are hostnames inside Compose networks; `localhost` only works when running the API on the host.
- Secrets belong in environment variables, never in `application.yaml` or `Dockerfile`.
- Ktor can serve HTML directly with `respondText(..., ContentType.Text.Html)`.

**Done when:**
- A fresh clone runs with `docker compose up --build`.
- Opening `http://localhost:8080/` lets you chat with Gemini through the browser.

---

## Project Structure

```text
PromptLog/
├─ module.yaml                      # Amper build configuration
├─ libs.versions.toml               # Version catalog
├─ kotlin / kotlin.bat              # Amper wrapper
├─ Dockerfile
├─ docker-compose.yml
├─ .env.example
├─ .gitignore
├─ README.md
├─ test-api.ps1                     # PowerShell smoke test
├─ resources/
│  ├─ application.yaml              # Ktor port config
│  └─ logback.xml
├─ src/
│  ├─ main.kt                       # embeddedServer(Netty) entry point
│  ├─ Application.kt                # module(), StatusPages, test helper
│  ├─ Routing.kt                    # REST routes + GET / UI route
│  ├─ ChatPage.kt                   # Single-page chat UI HTML
│  ├─ model/
│  │  ├─ Role.kt
│  │  ├─ Message.kt
│  │  ├─ Conversation.kt
│  │  ├─ NewMessage.kt
│  │  └─ LlmResult.kt
│  ├─ dto/
│  │  ├─ Requests.kt
│  │  ├─ Responses.kt
│  │  └─ Mappings.kt
│  ├─ database/
│  │  ├─ DatabaseFactory.kt
│  │  └─ tables/
│  │     ├─ ConversationsTable.kt
│  │     └─ MessagesTable.kt
│  ├─ repository/
│  │  ├─ ConversationRepository.kt
│  │  ├─ InMemoryConversationRepository.kt
│  │  └─ MySqlConversationRepository.kt
│  ├─ llm/
│  │  ├─ LlmClient.kt
│  │  └─ GeminiLlmClient.kt
│  └─ service/
│     ├─ ConversationService.kt
│     └─ ChatService.kt
└─ test/
   └─ ServerTest.kt
```

---

## Getting Started (Local Development on Windows)

### Prerequisites

- JDK 21
- Docker Desktop
- Google Gemini API key

### 1. Start MySQL in Docker

```powershell
docker run -d --name promptlog-mysql `
  -p 3306:3306 `
  -e MYSQL_ROOT_PASSWORD=root `
  -e MYSQL_DATABASE=promptlog `
  -e MYSQL_USER=promptlog `
  -e MYSQL_PASSWORD=promptlog `
  -v promptlog-mysql-data:/var/lib/mysql `
  mysql:8.4
```

### 2. Set environment variables

```powershell
$env:DATABASE_URL = "jdbc:mysql://localhost:3306/promptlog"
$env:DATABASE_USER = "promptlog"
$env:DATABASE_PASSWORD = "promptlog"
$env:GEMINI_API_KEY = "your_gemini_api_key"
$env:GEMINI_MODEL = "gemini-2.5-flash"
```

> If you created the database as `root`, set `DATABASE_USER=root` and `DATABASE_PASSWORD=your_password`.

### 3. Build, test, run

```powershell
.\kotlin.bat build
.\kotlin.bat test
.\kotlin.bat run
```

### 4. Open the chat UI

Go to:

```text
http://localhost:8080/
```

### 5. Or use the PowerShell smoke test

In a second terminal:

```powershell
.\test-api.ps1
```

---

## Getting Started (Docker Compose)

### 1. Package the JAR with Amper

```powershell
.\kotlin.bat package
Get-ChildItem -Recurse -Filter *.jar | Select-Object FullName
```

Update the `COPY` line in `Dockerfile` if the output JAR path differs from `build/libs/PromptLog.jar`.

### 2. Create `.env`

```powershell
Copy-Item .env.example .env
```

Edit `.env`:

```dotenv
GEMINI_API_KEY=your_real_key
GEMINI_MODEL=gemini-2.5-flash
```

### 3. Start everything

```powershell
docker compose up --build
```

API and UI: `http://localhost:8080/`

---

## API Reference

| Method | Endpoint | Description | Success | Errors |
|---|---|---|---|---|
| `GET` | `/` | Browser chat UI | `200` HTML | — |
| `POST` | `/conversations` | Create conversation (optional first message) | `201` ConversationResponse | `400` |
| `GET` | `/conversations?limit=&offset=` | List conversations | `200` List | — |
| `GET` | `/conversations/search?keyword=` | Search conversations by message content | `200` List | `400` |
| `GET` | `/conversations/{id}` | Get conversation with messages | `200` ConversationResponse | `400`, `404` |
| `POST` | `/conversations/{id}/messages` | Add message to conversation | `201` MessageResponse | `400`, `404` |
| `GET` | `/conversations/{id}/messages?keyword=&limit=&offset=` | List or search messages | `200` List | `400`, `404` |
| `POST` | `/chat` | Send prompt to Gemini and save both messages | `200` ChatResponse | `400`, `404`, `502` |

### Example `curl.exe` calls (PowerShell)

Create a conversation:

```powershell
curl.exe -i -X POST http://localhost:8080/conversations `
  -H "Content-Type: application/json" `
  -d '{\"firstMessage\":{\"role\":\"user\",\"content\":\"Hello PromptLog\"}}'
```

Chat:

```powershell
curl.exe -i -X POST http://localhost:8080/chat `
  -H "Content-Type: application/json" `
  -d '{\"prompt\":\"What is Kotlin?\",\"conversationId\":1}'
```

Fetch a conversation:

```powershell
curl.exe http://localhost:8080/conversations/1
```

Search messages:

```powershell
curl.exe "http://localhost:8080/conversations/1/messages?keyword=Kotlin"
```

Error response shape:

```json
{
  "error": "Conversation 999 not found",
  "code": "NOT_FOUND"
}
```

---

## Database Schema

### `conversations`

| Column | Type | Constraints |
|---|---|---|
| `id` | `INT` | Primary Key, Auto Increment |
| `created_at` | `BIGINT` | Not null (epoch millis) |

### `messages`

| Column | Type | Constraints |
|---|---|---|
| `id` | `INT` | Primary Key, Auto Increment |
| `conversation_id` | `INT` | FK → `conversations.id`, ON DELETE CASCADE |
| `role` | `VARCHAR(20)` | `user` / `assistant` / `system` |
| `content` | `TEXT` | Not null |
| `created_at` | `BIGINT` | Not null (epoch millis) |

---

## Key Kotlin Concepts Practiced

- **No `!!`** anywhere — safe calls, Elvis operator, `let`, `require`.
- **Immutability** with `val`, `List`, `data class`, and `copy()`.
- **Interfaces** (`ConversationRepository`, `LlmClient`) for testability and swapping implementations.
- **Sealed interfaces** and exhaustive `when` for predictable error handling.
- **Extension functions** for DTO mapping and route helpers.
- **Scope functions** (`apply`, `let`) where they improve readability.
- **Coroutines** (`suspend`, `Dispatchers.IO`, `Mutex`, `withLock`).
- **Ktor Server & Client** with `ContentNegotiation`, `StatusPages`, `HttpTimeout`.
- **Exposed 1.x DSL** with `org.jetbrains.exposed.v1.*` packages.
- **Environment-driven configuration** with no secrets in the repo.

---

## Common Pitfalls & Fixes

| Problem | Cause | Fix |
|---|---|---|
| `Cannot resolve symbol 'data'` | File named `.java` instead of `.kt` | Rename to `.kt` |
| `Unresolved reference 'model'` | Old uppercase `Models` package | Use lowercase `src/model` + `package com.example.model` |
| `Module function cannot be found` | Ktor `EngineMain` reflection issue | Use `embeddedServer(Netty, ...) { module() }` |
| `newSuspendedTransaction` unresolved | Exposed 1.x API change | Use `suspendTransaction` + `withContext(Dispatchers.IO)` |
| `insertAndGetId` type mismatch | Table is not `IdTable` | Use `insert { ... }` and read `statement[Table.id]` |
| `eq` unresolved | Missing import | `import org.jetbrains.exposed.v1.core.eq` |
| MySQL `Unknown database 'mypassword'` | Space after `-p` in `docker exec` | Use `-pPASSWORD` or interactive `-p` |
| Compose API cannot reach DB | Used `localhost` inside container | Use service name `mysql` |

---

## What I Learned (Personal Takeaways)

1. **Kotlin’s type system is a design tool.** Avoiding `!!` and using sealed types forces you to think about failure cases before writing handlers.
2. **Immutability prevents concurrency bugs.** Using `List` + `copy()` and `Mutex` made the in-memory store safe under concurrent requests.
3. **Separate DTOs from domain models early.** It keeps the API contract stable and prevents clients from sending IDs or timestamps.
4. **Coroutines + `Dispatchers.IO` are essential for JDBC.** Blocking database calls must not run on the Netty event loop.
5. **Exposed 1.x is powerful but version-sensitive.** `org.jetbrains.exposed.v1.*` packages and `suspendTransaction` are different from older 0.x tutorials.
6. **Ktor Client and Server share the same mental model.** `ContentNegotiation`, JSON serialization, and timeouts are straightforward once configured.
7. **Build tools and environment matter as much as syntax.** Amper, `.kt` extensions, source roots, module loading, and Docker networking caused real debugging work — and taught me how JVM projects actually run.
8. **Testing with fakes is a superpower.** Interfaces + `InMemoryConversationRepository` + `FakeLlmClient` made tests fast and independent of MySQL and the internet.

---

## Learning Template

If you want to follow the exact 7-day structure, use my Notion template:

👉 **[Kotlin 7-Day Learning Plan (Notion)](https://coursesmarialove.notion.site/Kotlin-7-Day-Learning-Plan-41d69e0c2e9281fda891d9f06e28d43b)**

---

## License

This project is for learning purposes. Feel free to fork it and adapt it to your own 7-day Kotlin journey.