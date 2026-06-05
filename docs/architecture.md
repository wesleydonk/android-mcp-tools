# Architecture

## Overview

```
:mcp-server          ← pure JVM Kotlin; no Android, no DI
    ↑                    McpTool, McpServerConfig, McpServerRunner
    ├── :mcp-android ← Android library; debug-only
    │       AndroidMcpTool, AndroidMcpServerConfig, McpService, LogcatTool
    └── :mcp-jvm     ← JVM library; desktop / CLI
            JvmMcpTool, JvmMcpServerConfig, McpServerHost
```

Both platform modules depend only on `:mcp-server`. They do not depend on each other.

## :mcp-server

### `McpTool`

```kotlin
fun interface McpTool {
    fun register(server: Server)  // plain fun — synchronous wiring only
}
```

A SAM interface. `register` is intentionally **not** suspend. It is called once at server startup to wire tool descriptors and handler lambdas onto the SDK `Server` instance. The handler lambdas passed to `Server.addTool { }` are already `suspend` (provided by the SDK), so all async work belongs there.

### `McpServerConfig`

An `interface` with an `open Builder`. The data class implementation is private to the module — consumers always see the interface type. The builder is `open` so `:mcp-android` and `:mcp-jvm` can subclass it without duplicating fields.

```kotlin
interface McpServerConfig {
    val serverName: String
    val serverVersion: String
    val port: Int
    val tools: List<McpTool>
}
```

### `McpServerRunner`

Wraps the MCP SDK `Server` and an embedded Ktor CIO engine. `start()` is synchronous — it calls `buildServer()` (which calls `McpTool.register` for each tool) then starts the Ktor engine. `stop()` calls `engine.stop(gracePeriodMillis, timeoutMillis)`.

The `/mcp` endpoint (SSE + POST back-channel) is registered by the SDK's `mcp { }` Ktor extension.

## :mcp-android

### `AndroidMcpTool`

```kotlin
interface AndroidMcpTool {
    val name: String
    val description: String
    suspend fun handle(context: Context, request: CallToolRequest): CallToolResult
}
```

The context-aware tool interface. `handle` is `suspend` — repository calls, DataStore reads, etc. are all safe inside it. Context is the application context; safe for Hilt `EntryPointAccessors` and Metro graph provider casts.

### `AndroidMcpServerConfig`

Subclasses `McpServerConfig.Builder`, delegating to the core config via `McpServerConfig by delegate`. Adds three overloads on top of the base `addTool(McpTool)`:

| Method | Purpose |
|---|---|
| `addTool(name, desc, schema?) { ctx, req -> }` | Inline suspend lambda |
| `addAndroidTool(AndroidMcpTool)` | Named class instance |
| `addAndroidTools(Collection<AndroidMcpTool>)` | Batch — for DI-injected sets |

The `context` is captured once at `buildConfig()` time (application context) and closed over into each tool's lambda. It is never stored in a static field.

Top-level DSL function:
```kotlin
fun androidMcpConfig(context: Context, block: AndroidMcpServerConfig.Builder.() -> Unit): AndroidMcpServerConfig
```

### `LogcatTool`

Built-in `McpTool` exposing two tools. Lives in `:mcp-android` because logcat is an Android concept — it is intentionally not available in `:mcp-jvm`.

| Tool name | Description |
|---|---|
| `logcat_tail` | Returns last N lines; optional tag/level filter. Max 2000 lines. |
| `logcat_clear` | Clears the logcat ring buffer. |

Uses `Runtime.exec(["logcat", ...])`. Implements `McpTool` (no Context required) so it can be registered via `addTool(LogcatTool())` in `AndroidMcpServerConfig`.

### `McpService`

A foreground `Service` whose lifecycle is driven by `ProcessLifecycleOwner`:

- `ON_START` → `startMcpServer()` — builds config, creates `McpServerRunner`, starts Ktor
- `ON_STOP` → `stopMcpServer()` — nulls runner, dispatches blocking `stop()` to `Dispatchers.IO`
- `onDestroy` → calls `stopMcpServer()` + cancels `serviceScope`

`ProcessLifecycleOwner` is used instead of `ActivityLifecycleCallbacks` because it debounces rotation-induced Activity recreation, avoiding false stop/start cycles that would drop an active adb connection.

`serviceScope` is a `CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)` scoped to the service lifetime. Its only job is dispatching the blocking `runner.stop()` off the main thread.

Returns `START_NOT_STICKY` from `onStartCommand` — no automatic restart after system kill.

The `buildConfig(context: Context)` open function is the single override point for consumers. It receives `applicationContext` directly from `onStartCommand`, so no holder or static field is needed.

**Debug enforcement:** crashes at runtime if `android.os.Build.TYPE == "user"`.

## :mcp-jvm

Mirrors `:mcp-android` structurally, with platform-appropriate equivalents:

| Android | JVM |
|---|---|
| `AndroidMcpTool` — `handle(context, request)` | `JvmMcpTool` — `handle(request)` (deps are constructor-injected) |
| `AndroidMcpServerConfig` / `androidMcpConfig { }` | `JvmMcpServerConfig` / `jvmMcpConfig { }` |
| `McpService` (foreground Service + ProcessLifecycleOwner) | `McpServerHost` (JVM shutdown hook) |

### `McpServerHost`

Two usage modes:

```kotlin
// Long-running process (CLI / daemon) — blocks until Ctrl+C / SIGTERM
McpServerHost(config).startAndAwait()

// Embedded (tests, app server) — manage explicitly
val host = McpServerHost(config)
host.start()
// ...
host.stop()
```

`start()` registers a `Runtime.addShutdownHook` thread that calls `runner.stop()` on JVM exit.

## Transport

The SDK's `mcp { }` Ktor extension mounts the MCP SSE transport at `/mcp`:

- `GET /mcp` — SSE stream (server → client notifications)
- `POST /mcp` — client → server messages

Connect from Claude Code / Claude Desktop:
```json
{ "mcpServers": { "my-app": { "type": "http", "url": "http://localhost:8383/mcp" } } }
```

For Android, port-forward first:
```bash
adb forward tcp:8383 tcp:8383
```

## DI integration strategy

`:mcp-android` declares Hilt and Metro as `compileOnly`. The library enforces no DI framework — consumers bring only what they use. The integration surface is:

1. **Hilt**: subclass `McpService` with `@AndroidEntryPoint`, inject `Set<AndroidMcpTool>`, call `addAndroidTools(tools)` in `buildConfig`.
2. **Metro**: cast `context` to `AppGraphProvider<AppGraph>` inside `buildConfig`, pull `graph.mcpTools`.
3. **Plain**: override `buildConfig`, instantiate tools directly.

For tools that need entry-point lookups despite not being in the DI graph:
```kotlin
// Hilt
val dep = EntryPointAccessors.fromApplication(context, MyEntryPoint::class.java).dep()

// Metro
val dep = (context as AppGraphProvider<AppGraph>).appGraph.dep
```
