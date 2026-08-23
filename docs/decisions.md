# Design decisions

Every deliberate design choice made during the initial design session, with the reasoning. Recorded so future changes are made with context rather than by accident.

---

## Option B: app hosts the MCP server (not client)

**Decision:** the library makes the Android app act as an MCP *server* that AI tools connect to, rather than an MCP *client* that calls out to external servers.

**Rationale:** the goal is to let an agent (Claude Code / Claude Desktop) introspect and interact with a running Android app — reading logcat, triggering debug operations, inspecting state. That requires the app to expose tools, which is the server role.

---

## `:mcp-server` is pure JVM with no Android dependency

**Decision:** the core module (`McpTool`, `McpServerConfig`, `McpServerRunner`, built-in tools) has no Android dependency whatsoever.

**Rationale:** makes the core unit-testable on JVM without Robolectric or a device; enables the `:mcp-jvm` module to reuse the same core without modification; keeps the dependency graph clean and prevents accidental Android API usage in shared code.

---

## `McpTool.register` is a plain (non-suspend) fun

**Decision:** `register(server: Server)` is not suspend. The handler lambdas passed to `Server.addTool { }` are suspend (SDK-provided).

**Rationale:** `register` is pure wiring — it calls `server.addTool(...)` and returns. Making it suspend adds complexity with no benefit: there is no async work at registration time. All async work (repository calls, DataStore reads) belongs in the handler lambda which is already in a suspend context.

This was explicitly revisited and confirmed: an earlier draft made `register` suspend, which was reverted after clarification that only the per-call handler block needs to be suspendable.

---

## `McpServerConfig` is an interface, not a class

**Decision:** `McpServerConfig` is an `interface` with an `open Builder`. The concrete data class implementation is private.

**Rationale:** allows `AndroidMcpServerConfig` and `JvmMcpServerConfig` to implement it via Kotlin's `by delegate` pattern, extending the builder without inheritance of a concrete class. Consumers always receive the interface type, keeping the public API stable.

---

## `McpServerConfig.Builder` is `open`

**Decision:** the builder is `open` so platform-specific subclasses (`AndroidMcpServerConfig.Builder`, `JvmMcpServerConfig.Builder`) can add overloads without duplicating the `serverName`, `port`, `addTool(McpTool)` fields.

**Rationale:** avoids copy-paste of common builder state across two platform modules.

---

## `McpContextHolder` was removed

**Decision:** there is no global/static context holder. Context flows from `McpService.onStartCommand` into `buildConfig(context)` and from there into closed-over lambdas.

**Rationale:** global mutable state is a footgun — it leaks context references, makes testing harder, and creates subtle ordering bugs. The `buildConfig(context: Context)` override point makes the flow explicit and testable. This was a deliberate refactor during the design session.

---

## `AndroidMcpTool.handle` receives `context` as a parameter

**Decision:** the Android tool interface passes `applicationContext` to each `handle(context, request)` invocation rather than having tools capture it at construction time.

**Rationale:** avoids tools needing a Context constructor parameter just to reach their DI container. This is especially useful for Hilt entry-point lookups and Metro graph provider casts, which need the application context but are otherwise independent of it. The context is application-scoped so there are no lifecycle concerns with closing over it in lambdas.

---

## `JvmMcpTool.handle` does NOT receive context

**Decision:** the JVM tool interface is `handle(request): CallToolResult` with no context parameter.

**Rationale:** on JVM there is no Android context concept. All dependencies are provided via constructor injection (Koin, Dagger, plain objects). Passing a synthetic "context" would be an Android-ism that doesn't belong on the JVM target.

---

## Hilt and Metro are `compileOnly` in `:mcp-android`

**Decision:** `hilt-android` and `metro-runtime` are declared `compileOnly` in `:mcp-android`'s `build.gradle.kts`.

**Rationale:** the library must not force a DI framework on consumers. An app using plain instantiation should not pull in Hilt or Metro transitively. `compileOnly` lets the library reference annotations in KDoc examples and type-check against them without requiring them at runtime.

---

## `McpService` uses `ProcessLifecycleOwner`, not `ActivityLifecycleCallbacks`

**Decision:** the service observes `ProcessLifecycleOwner.get().lifecycle` for `ON_START`/`ON_STOP` events.

**Rationale:** `ActivityLifecycleCallbacks` fires for every Activity recreation including rotation, which would stop and restart the MCP server mid-session (dropping the adb connection). `ProcessLifecycleOwner` applies a short debounce (~700ms) that absorbs rotation-induced Activity recreation. It correctly represents "is the app foregrounded" rather than "is an Activity running".

This was inspired by the `kaeawc/android-mcp-sdk` lifecycle config, but implemented without its `LifecycleConfig` flag system (which was deemed over-engineering for a single-purpose debug library).

---

## `McpService` returns `START_NOT_STICKY`

**Decision:** `onStartCommand` returns `START_NOT_STICKY` instead of `START_STICKY`.

**Rationale:** `START_STICKY` would have Android restart the service with a null intent after being killed by the low-memory killer. For a debug-only tool there is no value in headless resurrection — the developer re-launches the app. `START_NOT_STICKY` is the honest signal.

---

## `stopMcpServer()` dispatches to `Dispatchers.IO`

**Decision:** `McpServerRunner.stop()` (which calls `engine.stop(gracePeriodMillis, timeoutMillis)`) is dispatched on `Dispatchers.IO` inside a `serviceScope` coroutine.

**Rationale:** `engine.stop()` is a blocking call with a configurable grace period (500ms) + timeout (1000ms). Calling it on the main thread in `onDestroy` would block the main thread for up to 1.5 seconds. Dispatching to IO keeps the main thread responsive.

---

## `McpServerHost` has both `startAndAwait()` and `start()`/`stop()`

**Decision:** the JVM host exposes two usage modes — blocking (`startAndAwait`) and explicit lifecycle (`start`/`stop`).

**Rationale:** `startAndAwait` is the right default for `main()` entry points (CLI tools, daemons) where the MCP server is the sole purpose of the process. `start`/`stop` is necessary for embedding the server in a larger process (test suites, app servers) where blocking `main` is not acceptable.

---

## `LogcatTool` is Android-exclusive

**Decision:** `LogcatTool` lives in `:mcp-android` and is not available in `:mcp-jvm`.

**Rationale:** `logcat` is an Android concept. Shipping it in `:mcp-server` was convenient but misleading — a JVM desktop process would never have a useful logcat buffer. Placing it in `:mcp-android` makes the module boundary match the semantic boundary. It still implements `McpTool` (no Context required) so it registers via the same `addTool(LogcatTool())` call.

---

## `fun interface McpTool` (SAM)

**Decision:** `McpTool` is declared as `fun interface` rather than a regular `interface`.

**Rationale:** enables SAM conversion — consumers can pass a lambda directly (`addTool(LogcatTool())` and also `McpTool { server -> ... }`). The single-method contract is enforced by the compiler. Note: `fun interface` with a `suspend` SAM member does not support lambda SAM conversion in Kotlin; this was a secondary reason `register` was kept non-suspend.

---

## The server binds `127.0.0.1` by default

**Decision:** `McpServerConfig` carries a `host` field defaulting to `DEFAULT_HOST` (`127.0.0.1`), passed to `embeddedServer(CIO, host = ..., port = ...)`.

**Rationale:** Ktor's default is `0.0.0.0` — every interface. On Android that was already looser than the README claimed ("never reachable over the network by default"); on a JVM desktop process it means an app on a shared network exposes every registered debug tool to anyone who can route to the port. Loopback costs nothing: `adb forward` still works, because adbd connects to the device's own loopback, and a desktop agent runs on the same machine as the server. LAN exposure remains available as a deliberate `host = "0.0.0.0"` opt-in rather than a default.

---

## `McpServerHost.start()` / `stop()` are idempotent, with one shutdown hook per instance

**Decision:** the host guards both calls with a `running` flag under `@Synchronized`, allocates a single hook thread as a field, registers it in `start()`, and deregisters it in `stop()` (inside `runCatching`).

**Rationale:** the original `start()` called `Runtime.addShutdownHook` on every invocation and `stop()` never removed any. For a `main()` that starts once and exits that is invisible, but the Compose Multiplatform desktop use case — a debug-menu toggle wired to `start()` / `stop()` — accumulates a hook per toggle and a second `start()` would attempt a second engine bind on the same port. `removeShutdownHook` throws while shutdown is in progress, which is precisely the case where `stop()` was invoked *by* the hook, so the removal is wrapped rather than guarded by a flag.

---

## `McpServerHost` has no debug-build check

**Decision:** `McpService` crashes on non-debuggable builds; `McpServerHost` deliberately does not attempt an equivalent.

**Rationale:** on Android the runtime can ask whether the installed app is debuggable. The JVM has no such notion — a packaged desktop app is indistinguishable from one launched by Gradle except through the consumer's own conventions (system property, env var, source-set separation). A check invented by the library would either be trivially wrong or forced onto every consumer. The README documents the gating patterns instead, and this asymmetry is called out in both docs so it is not read as an oversight.

---

## `:mcp-jvm` has no additional dependencies beyond `:mcp-server`

**Decision:** `:mcp-jvm/build.gradle.kts` only declares `api(project(":mcp-server"))`.

**Rationale:** `:mcp-server` already transitively provides Ktor, the MCP SDK, and coroutines. SLF4J (used in `McpServerHost` for logging) is pulled transitively by Ktor. Adding explicit dependencies would be redundant and could create version conflicts.
