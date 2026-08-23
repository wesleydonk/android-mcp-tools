# android-mcp-tools

A Gradle multi-module library for hosting an [MCP (Model Context Protocol)](https://modelcontextprotocol.io) server directly inside an Android app or JVM desktop process. Built on the official [`io.modelcontextprotocol:kotlin-sdk`](https://github.com/modelcontextprotocol/kotlin-sdk).

> **Debug/development use only.** The library enforces this at runtime — `McpService` crashes if the app is not a debuggable build.

---

## What it does

android-mcp-tools lets AI agents (opencode, Claude Code, Claude Desktop, or any MCP client) talk to your running Android app over `adb forward`. Once connected, an agent can:

- Tail and filter logcat output in real time
- Query app state, call debug APIs, inspect SharedPreferences — anything you expose as a tool
- Automate debugging workflows without leaving the chat interface

The server runs inside a foreground `Service` and is reachable at `http://localhost:8383/mcp` after a single `adb forward` command.

---

## How it works

```
AI agent (opencode / Claude Code / Claude Desktop)
        │  HTTP/SSE  (MCP protocol)
        ▼
http://localhost:8383/mcp
        │  adb forward tcp:8383 tcp:8383
        ▼
Android device / emulator
  ┌─────────────────────────────┐
  │  McpService (foreground)    │
  │    └─ McpServerRunner       │  ← Ktor CIO + MCP SDK
  │         └─ your McpTools    │  ← logcat, app info, …
  └─────────────────────────────┘
```

The MCP SDK's `mcp { }` Ktor extension mounts two HTTP endpoints:

| Endpoint | Direction | Purpose |
|---|---|---|
| `GET /mcp` | server → client | SSE stream (notifications, tool results) |
| `POST /mcp` | client → server | Tool calls, capability negotiation |

`McpService` observes `ProcessLifecycleOwner` to start and stop the embedded server with the app's foreground lifecycle, avoiding false restarts during Activity recreation (e.g. rotation).

---

## Module map

| Module | Kind | Purpose |
|---|---|---|
| `:mcp-server` | `kotlin("jvm")` | Core engine. `McpTool`, `McpServerConfig`, `McpServerRunner`. Zero Android/DI dependencies. |
| `:mcp-android` | `com.android.library` | Android layer. `AndroidMcpTool`, `AndroidMcpServerConfig`, `McpService`. |
| `:mcp-jvm` | `kotlin("jvm")` | JVM desktop layer. `JvmMcpTool`, `JvmMcpServerConfig`, `McpServerHost`. |
| `:mcp-android-metro-sample` | Android app | End-to-end sample using Metro for DI. |
| `:mcp-android-hilt-sample` | Android app | End-to-end sample using Hilt for DI. |

`:mcp-android` and `:mcp-jvm` depend on `:mcp-server` only — they do not depend on each other.

---

## Built-in tools

`LogcatTool` is included in `:mcp-android`. It is Android-exclusive — logcat is an Android concept and the tool is intentionally not available on JVM desktop targets.

| Tool name | Description |
|---|---|
| `logcat_tail` | Returns the last N lines from logcat (max 2000). Accepts optional `tag` and `level` filters. |
| `logcat_clear` | Clears the logcat ring buffer. |

---

## Sample apps

Two sample apps demonstrate end-to-end integration of `:mcp-android`. Both expose the same tools (`logcat_tail`, `logcat_clear`, `app_info`, `cat_fact`) and share the same UI — they differ only in how DI is wired.

| Module | DI framework | Application ID |
|---|---|---|
| `:mcp-android-metro-sample` | [Metro](https://github.com/ZacSweers/metro) | `dev.wesleydonk.mcp.sample.metro` |
| `:mcp-android-hilt-sample` | [Hilt](https://dagger.dev/hilt/) | `dev.wesleydonk.mcp.sample.hilt` |

### Running the Metro sample

```bash
# Install and launch the Metro sample on a connected device or emulator
./gradlew :mcp-android-metro-sample:installDebug
adb shell am start -n dev.wesleydonk.mcp.sample.metro/.MainActivity

# Forward the MCP port
adb forward tcp:8383 tcp:8383
```

### Running the Hilt sample

```bash
# Install and launch the Hilt sample on a connected device or emulator
./gradlew :mcp-android-hilt-sample:installDebug
adb shell am start -n dev.wesleydonk.mcp.sample.hilt/.MainActivity

# Forward the MCP port
adb forward tcp:8383 tcp:8383
```

Both samples start their `McpService` automatically from `Application.onCreate()`. After forwarding the port, configure your MCP client to connect at `http://localhost:8383/mcp` (see [Connecting an AI agent](#connecting-an-ai-agent)).

---

## Publishing to mavenLocal

If you want to consume the library from another project on the same machine without a remote Maven repository, publish all three modules to your local Maven cache first.

### 1. Clone and publish

```bash
git clone https://github.com/wesleydonk/android-mcp-tools.git
cd android-mcp-tools
./gradlew :mcp-server:publishToMavenLocal \
          :mcp-android:publishToMavenLocal \
          :mcp-jvm:publishToMavenLocal
```

This installs the following artifacts under `~/.m2/repository/dev/wesleydonk/mcp/`:

| Artifact | Coordinates |
|---|---|
| Core engine | `dev.wesleydonk.mcp:mcp-server:0.1.0-LOCAL` |
| Android layer | `dev.wesleydonk.mcp:mcp-android:0.1.0-LOCAL` |
| JVM layer | `dev.wesleydonk.mcp:mcp-jvm:0.1.0-LOCAL` |

### 2. Add `mavenLocal()` to your project

In your consumer project's `settings.gradle.kts`, add `mavenLocal()` as a repository. Place it **before** `mavenCentral()` so the local artifact takes precedence.

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        mavenLocal()
        google()
        mavenCentral()
    }
}
```

### 3. Declare the dependency

```kotlin
// app/build.gradle.kts
dependencies {
    debugImplementation("dev.wesleydonk.mcp:mcp-android:0.1.0-LOCAL")
}
```

For JVM projects:

```kotlin
dependencies {
    implementation("dev.wesleydonk.mcp:mcp-jvm:0.1.0-LOCAL")
}
```

`mcp-server` is a transitive dependency of both — you do not need to declare it separately.

---

## Android integration

### 1. Add the dependency

```kotlin
// app/build.gradle.kts
dependencies {
    debugImplementation("dev.wesleydonk.mcp:mcp-android:0.1.0-LOCAL")
}
```

### 2. Subclass `McpService`

Create a `Service` subclass and override `buildConfig`. This is the only required step.

```kotlin
class AppMcpService : McpService() {

    override fun buildConfig(context: Context): AndroidMcpServerConfig =
        androidMcpConfig(context) {
            serverName = "my-app"
            addTool(LogcatTool())                   // built-in Android logcat tools
            addAndroidTool(AppInfoTool(context))    // your custom tools
        }
}
```

### 3. Register in the manifest

Restrict the service to debug builds so it is never shipped to users.

```xml
<!-- src/debug/AndroidManifest.xml -->
<service
    android:name=".AppMcpService"
    android:foregroundServiceType="specialUse"
    android:exported="false" />
```

### 4. Start the service

```kotlin
// In Application.onCreate() or a debug launcher Activity
if (BuildConfig.DEBUG) {
    startService(Intent(this, AppMcpService::class.java))
}
```

### 5. Forward the port and connect

```bash
adb forward tcp:8383 tcp:8383
```

Then configure your MCP client. See the section below for client-specific instructions.

The default port is `8383`. Override it with `port = 1234` inside the `androidMcpConfig { }` block.

---

## Connecting an AI agent

### opencode

Add the server to `~/.config/opencode/opencode.json` (global) or to `opencode.json` in your project root (project-scoped):

```json
{
  "$schema": "https://opencode.ai/config.json",
  "mcp": {
    "my-app": {
      "type": "remote",
      "url": "http://localhost:8383/mcp"
    }
  }
}
```

> **Note:** opencode uses `type: "remote"` for HTTP/SSE servers, not `"http"`.

To temporarily disable the server without removing the entry, add `"enabled": false`.

### Claude Code

Add the server to `~/.claude/mcp.json` (global) or `.mcp.json` in the project root:

```json
{
  "mcpServers": {
    "my-app": { "type": "http", "url": "http://localhost:8383/mcp" }
  }
}
```

### Claude Desktop

Edit `~/Library/Application Support/Claude/claude_desktop_config.json` (macOS) or `%APPDATA%\Claude\claude_desktop_config.json` (Windows):

```json
{
  "mcpServers": {
    "my-app": { "type": "http", "url": "http://localhost:8383/mcp" }
  }
}
```

All three clients connect to the same `http://localhost:8383/mcp` endpoint after running `adb forward`.

---

## Writing a custom tool

Implement `AndroidMcpTool`. The `handle` function is `suspend` — coroutines, Retrofit, DataStore, and Room queries are all safe to call here.

```kotlin
class AppInfoTool(private val context: Context) : AndroidMcpTool {

    override val name = "app_info"
    override val description = "Returns the app's version name and package name."

    override suspend fun handle(
        context: Context,
        request: CallToolRequest,
    ): CallToolResult {
        val pm = context.packageManager
        val info = pm.getPackageInfo(context.packageName, 0)
        return CallToolResult(
            content = listOf(
                TextContent(text = "Package: ${info.packageName}, version: ${info.versionName}")
            )
        )
    }
}
```

For inline tools without a dedicated class, use the lambda overload:

```kotlin
androidMcpConfig(context) {
    addTool(name = "ping", description = "Returns pong.") { _, _ ->
        CallToolResult(content = listOf(TextContent(text = "pong")))
    }
}
```

---

## DI integration

`:mcp-android` declares Hilt and Metro as `compileOnly` — no DI framework is forced on consumers. Pick what your app uses.

### Hilt

```kotlin
@AndroidEntryPoint
class AppMcpService : McpService() {

    @Inject lateinit var tools: Set<@JvmSuppressWildcards AndroidMcpTool>

    override fun buildConfig(context: Context) = androidMcpConfig(context) {
        addTool(LogcatTool())
        addAndroidTools(tools)
    }
}

// Tool binding
@Module @InstallIn(SingletonComponent::class)
abstract class McpModule {
    @Binds @IntoSet abstract fun bindAppInfo(impl: AppInfoTool): AndroidMcpTool
}
```

### Metro

```kotlin
class AppMcpService : McpService() {

    override fun buildConfig(context: Context) = androidMcpConfig(context) {
        val graph = (context.applicationContext as AppGraphProvider<AppGraph>).appGraph
        addAndroidTools(graph.mcpTools)
    }
}

// Tool contribution
@ContributesIntoSet(AppScope::class)
@Inject
class AppInfoTool : AndroidMcpTool { ... }

// Graph interface
@DependencyGraph(AppScope::class)
interface AppGraph {
    val mcpTools: Set<AndroidMcpTool>
}
```

### No DI (plain)

```kotlin
class AppMcpService : McpService() {

    override fun buildConfig(context: Context) = androidMcpConfig(context) {
        addTool(LogcatTool())
        addAndroidTool(AppInfoTool())
        addAndroidTool(MyOtherTool())
    }
}
```

---

## JVM desktop usage

`:mcp-jvm` mirrors the Android module for desktop/CLI processes.

```kotlin
fun main() {
    McpServerHost(jvmMcpConfig {
        serverName = "my-desktop-app"
        addJvmTool(MyJvmTool())
    }).startAndAwait()  // blocks until Ctrl+C / SIGTERM
}
```

`startAndAwait()` parks the calling thread, so it suits processes whose only job is the MCP server — CLI tools and daemons. Anything with a UI uses `start()` / `stop()` instead (see below).

No `adb forward` is needed on desktop: the agent and the server share a machine, so `http://localhost:8383/mcp` works as soon as the process is up.

---

## Compose Multiplatform desktop

`:mcp-server` and `:mcp-jvm` are plain `kotlin("jvm")` modules, so a Compose Multiplatform desktop target consumes them unchanged. The dependency belongs to the **desktop source set** — putting it in `commonMain` fails to resolve in a project that also targets Android, iOS, or wasm.

```kotlin
kotlin {
    jvm("desktop")
    jvmToolchain(17)  // 17 or newer — :mcp-server and :mcp-jvm are compiled at 17

    sourceSets {
        val desktopMain by getting {
            dependencies {
                implementation("dev.wesleydonk.mcp:mcp-jvm:0.1.0-LOCAL")
            }
        }
    }
}
```

### Wire the host into `application { }`

`application { }` is the desktop equivalent of `ProcessLifecycleOwner` — it owns the process lifetime, so it is where the server starts and stops. Do **not** call `startAndAwait()` here: it joins the main thread and the window never appears.

```kotlin
fun main() = application {
    val mcp = remember {
        McpServerHost(jvmMcpConfig {
            serverName = "my-desktop-app"
            addJvmTools(myTools)
        })
    }

    DisposableEffect(Unit) {
        mcp.start()
        onDispose { mcp.stop() }
    }

    Window(onCloseRequest = ::exitApplication, title = "My App") {
        App()
    }
}
```

`start()` and `stop()` are idempotent and re-enterable, so a debug-menu toggle can flip the server on and off for the life of the process.

### Gating is yours to write

`McpService` refuses to start on non-debuggable Android builds. `McpServerHost` has no equivalent check — the JVM has no `Build.TYPE` to read — so gate the `start()` call yourself:

```kotlin
DisposableEffect(Unit) {
    val enabled = System.getProperty("mcp.enabled")?.toBoolean() ?: false
    if (enabled) mcp.start()
    onDispose { mcp.stop() }
}
```

Better still, keep the MCP wiring in a debug-only source set so it is not compiled into the distribution at all.

### Sharing tools with an Android target

Tools cannot be declared in `commonMain` today: `JvmMcpTool` lives in a `kotlin("jvm")` module and `AndroidMcpTool` in an Android library, so neither is visible from shared code. Both reduce to `suspend (CallToolRequest) -> CallToolResult`, so the workaround is a common interface plus two thin adapters:

```kotlin
// commonMain (or an intermediate jvmAndAndroidMain source set)
interface AppTool {
    val name: String
    val description: String
    suspend fun handle(request: CallToolRequest): CallToolResult
}

// desktopMain
class DesktopToolAdapter(private val tool: AppTool) : JvmMcpTool {
    override val name get() = tool.name
    override val description get() = tool.description
    override suspend fun handle(request: CallToolRequest) = tool.handle(request)
}

// androidMain
class AndroidToolAdapter(private val tool: AppTool) : AndroidMcpTool {
    override val name get() = tool.name
    override val description get() = tool.description
    override suspend fun handle(context: Context, request: CallToolRequest) = tool.handle(request)
}
```

The MCP SDK itself is multiplatform, but it publishes no iOS variants — so if your `commonMain` has to compile for iOS, `AppTool` belongs in an intermediate source set shared by the JVM and Android targets rather than in `commonMain`.

### Packaging caveats

The library is debug-only and should not reach a packaged distribution. If you ship it anyway:

- **jlink prunes JDK modules.** Ktor CIO, coroutines, and SLF4J need modules that are dropped from the generated runtime image. Run `./gradlew suggestRuntimeModules` and add what it prints to `nativeDistributions { modules(...) }`.
- **ProGuard is on for release distributions.** `packageReleaseDistributionForCurrentOS` strips kotlinx.serialization serializers and Ktor's `ServiceLoader` registrations — a failure that appears only in the packaged release build, never in `run`.

---

## Security considerations

- The server binds `127.0.0.1` by default (`McpServerConfig.DEFAULT_HOST`). It is reachable from the same machine only — on Android that includes `adb forward`, which connects to the device's loopback. Setting `host = "0.0.0.0"` publishes every registered tool to anyone who can route to the port; do it deliberately or not at all.
- `McpService` calls `check(applicationInfo.flags and FLAG_DEBUGGABLE != 0)` on start. It will throw on production (non-debuggable) builds — this is intentional and must not be removed.
- Declare the `<service>` only in `src/debug/AndroidManifest.xml` to ensure it is stripped from release APKs by the build system.
- `McpServerHost` has no debug-build check of its own. On desktop, gate `start()` yourself (see [Compose Multiplatform desktop](#compose-multiplatform-desktop)).

---

## License

Apache 2.0 — see [LICENSE](LICENSE).
