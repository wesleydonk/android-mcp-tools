# android-mcp-tools

A Gradle multi-module library for hosting an MCP (Model Context Protocol) server inside an Android app or JVM desktop process, built on the **official `io.modelcontextprotocol:kotlin-sdk`**. Intended for debug/development use only — not for production.

## Purpose

Exposes Android app internals (logcat, device state, app-specific debug tools) to AI agents such as Claude Code or Claude Desktop via the MCP protocol over HTTP/SSE, reachable through `adb forward`.

## Module map

| Module | Kind | Purpose |
|---|---|---|
| `:mcp-server` | `kotlin("jvm")` | Core: `McpTool`, `McpServerConfig`, `McpServerRunner`. No Android, no DI. |
| `:mcp-android` | `com.android.library` | Android: `AndroidMcpTool`, `AndroidMcpServerConfig`, `McpService`. Debug-only. |
| `:mcp-jvm` | `kotlin("jvm")` | JVM desktop: `JvmMcpTool`, `JvmMcpServerConfig`, `McpServerHost`. |
| `:mcp-android-metro-sample` | Android app | Android sample using Metro DI. |
| `:mcp-android-hilt-sample` | Android app | Android sample using Hilt DI. |

See [`docs/architecture.md`](docs/architecture.md) for the full design.

## Key source files

```
mcp-server/src/main/kotlin/dev/wesleydonk/mcp/
  server/McpServerConfig.kt     # interface + open Builder; internal data class impl
  server/McpServerRunner.kt     # starts/stops embedded Ktor CIO server
  tools/McpTool.kt              # fun interface { fun register(server: Server) }

mcp-android/src/main/kotlin/dev/wesleydonk/mcp/android/
  AndroidMcpTool.kt             # interface with suspend handle(context, request)
  AndroidMcpServerConfig.kt     # adds addTool{ctx,req->} + addAndroidTool overloads
  service/McpService.kt         # foreground Service; ProcessLifecycleOwner driven
  tools/LogcatTool.kt           # built-in logcat_tail + logcat_clear tools (Android-only)

mcp-jvm/src/main/kotlin/dev/wesleydonk/mcp/jvm/
  JvmMcpTool.kt                 # interface with suspend handle(request)
  JvmMcpServerConfig.kt         # adds addTool{req->} + addJvmTool overloads
  McpServerHost.kt              # start/stop + shutdown hook; startAndAwait() for CLI
```

## Constraints and invariants

- **`:mcp-server` has zero Android/DI dependencies** — it must stay pure JVM. If you add a dependency here, check it does not pull in Android APIs.
- **`:mcp-android` declares Hilt and Metro as `compileOnly`** — the library must not force a DI framework on consumers.
- **`McpTool.register` is a plain (non-suspend) function** — it only wires descriptors and lambdas. Suspend work belongs inside the `server.addTool { }` handler lambda, which is already suspend (provided by the SDK).
- **`McpService` is debug-only** — it crashes at runtime if `Build.TYPE == "user"`. Never remove this check.
- **`McpService` uses `START_NOT_STICKY`** — intentional. If the system kills the service, the developer re-launches the app.
- **No global state / singletons** — `McpContextHolder` was explicitly removed. Context flows through `buildConfig(context: Context)` → closed over in lambdas at build time.
- **`McpServerConfig.host` defaults to `127.0.0.1`** (`DEFAULT_HOST`). Do not change the default to `0.0.0.0` — that publishes every registered tool to the local network. `adb forward` is unaffected by the loopback bind.
- **`McpServerHost.start()`/`stop()` are idempotent** and register exactly one shutdown hook per instance (added on start, removed on stop). A desktop UI toggle relies on this.
- **`McpServerHost` has no debug-build check** — unlike `McpService`. Deliberate: the JVM has no `Build.TYPE`. Consumers gate `start()` themselves.

## How to connect an agent

```bash
# 1. Run a debug build of the host app on a connected device
# 2. Forward the port
adb forward tcp:8383 tcp:8383
# 3. Add to Claude Code mcp.json (or Claude Desktop config)
{
  "mcpServers": {
    "pablo": { "type": "http", "url": "http://localhost:8383/mcp" }
  }
}
```

Default port is `8383` (`McpServerConfig.DEFAULT_PORT`), default host `127.0.0.1` (`McpServerConfig.DEFAULT_HOST`).

On JVM desktop (including Compose Multiplatform desktop targets) skip step 2 — the agent and the server share a machine. See the Compose Multiplatform section of `README.md` for the `application { }` wiring, and note that tools cannot be declared in `commonMain` today: `:mcp-server` is `kotlin("jvm")`, so a CMP app sharing tools between its android and desktop targets needs a project-local common interface plus per-target adapters.

## DI integration patterns

### Hilt (Android)
```kotlin
@AndroidEntryPoint
class AppMcpService : McpService() {
    @Inject lateinit var tools: Set<@JvmSuppressWildcards AndroidMcpTool>
    override fun buildConfig(context: Context) = androidMcpConfig(context) {
        addAndroidTools(tools)
    }
}

// Tool:
@Inject class MyTool(val repo: MyRepo) : AndroidMcpTool {
    override val name = "my_tool"
    override val description = "..."
    override suspend fun handle(context: Context, request: CallToolRequest) = ...
}

// Binding:
@Module @InstallIn(SingletonComponent::class)
abstract class McpModule {
    @Binds @IntoSet abstract fun bind(impl: MyTool): AndroidMcpTool
}
```

### Metro (Android)
```kotlin
class AppMcpService : McpService() {
    override fun buildConfig(context: Context) = androidMcpConfig(context) {
        val graph = (context as AppGraphProvider<AppGraph>).appGraph
        addAndroidTools(graph.mcpTools)
    }
}

// Tool:
@ContributesIntoSet(AppScope::class)
@Inject class MyTool(val repo: MyRepo) : AndroidMcpTool { ... }

// AppGraph:
@DependencyGraph(AppScope::class)
interface AppGraph {
    val mcpTools: Set<AndroidMcpTool>
}
```

### Koin (JVM)
```kotlin
fun main() {
    val koin = startKoin { modules(appModule) }.koin
    McpServerHost(jvmMcpConfig {
        addJvmTools(koin.getAll<JvmMcpTool>())
    }).startAndAwait()
}
```

## Open TODOs / next steps

- [x] Write unit tests for `McpServerConfig`, `McpServerRunner`, and `LogcatTool` using `ChannelTransport` (the SDK's in-memory transport) from `io.modelcontextprotocol:kotlin-sdk-testing`
- [ ] Add an Android instrumented smoke test: start `McpService`, curl the `/mcp` endpoint via adb
- [ ] Consider adding more built-in tools beyond `LogcatTool` (e.g. `AppInfoTool`, `SharedPreferencesTool`)
- [ ] Publish `:mcp-android` and `:mcp-jvm` to Maven (GitHub Packages or MavenCentral)
- [ ] Consider converting `:mcp-server` to `kotlin("multiplatform")` (`jvm()` + `androidTarget()`) so `McpTool`/`McpServerConfig` are usable from `commonMain` in Compose Multiplatform apps
- [ ] Add a `sample/` manifest debug variant so the sample builds without uncommenting the `@AndroidEntryPoint` blocks
