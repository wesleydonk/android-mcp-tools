package dev.wesleydonk.mcp.sample.desktop

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.modelcontextprotocol.kotlin.sdk.client.mcpStreamableHttp
import io.modelcontextprotocol.kotlin.sdk.types.TextContent
import java.io.File
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Launches the desktop app as its own process, then calls one of its tools over MCP the
 * way an agent would. The PID in the result proves it was served by the app, not here.
 */
class McpDesktopAppTest {

    @Test
    fun `a tool result is retrieved from the running desktop app`() {
        val port = ServerSocket(0).use { it.localPort }
        val log = File.createTempFile("mcp-desktop-sample", ".log")
        val app = launchApp(port, log)

        try {
            awaitPort(port, app, log)

            runBlocking {
                HttpClient(CIO).use { http ->
                    val client = http.mcpStreamableHttp("http://127.0.0.1:$port/mcp")
                    try {
                        val names = client.listTools().tools.map { it.name }
                        assertTrue("echo" in names, "expected echo in $names")

                        val result = client.callTool("echo", mapOf("message" to "hello desktop"))
                        val text = (result.content.firstOrNull() as? TextContent)?.text
                        assertEquals("echo: hello desktop (pid=${app.pid()})", text)
                    } finally {
                        client.close()
                    }
                }
            }
        } catch (failure: Throwable) {
            println("--- desktop app output ---\n${log.readText()}")
            throw failure
        } finally {
            app.destroy()
            if (!app.waitFor(20, TimeUnit.SECONDS)) app.destroyForcibly()
            log.delete()
        }
    }

    private fun launchApp(port: Int, log: File): Process {
        val java = File(File(System.getProperty("java.home"), "bin"), "java").absolutePath
        val classpath = requireNotNull(System.getProperty("mcp.sample.classpath"))
        val mainClass = requireNotNull(System.getProperty("mcp.sample.mainClass"))

        return ProcessBuilder(java, "-cp", classpath, mainClass, "--port=$port")
            .redirectErrorStream(true)
            .redirectOutput(log)
            .start()
    }

    private fun awaitPort(port: Int, app: Process, log: File, timeoutMillis: Long = 60_000L) {
        val deadline = System.currentTimeMillis() + timeoutMillis
        while (System.currentTimeMillis() < deadline) {
            check(app.isAlive) { "the desktop app exited early:\n${log.readText()}" }
            val connected = runCatching {
                Socket().use { it.connect(InetSocketAddress("127.0.0.1", port), 500) }
            }.isSuccess
            if (connected) return
            Thread.sleep(250L)
        }
        error("the app did not serve port $port within ${timeoutMillis}ms:\n${log.readText()}")
    }
}
