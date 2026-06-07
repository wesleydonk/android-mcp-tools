package dev.wesleydonk.mcp.android

import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.wesleydonk.mcp.android.tools.LogcatTool
import dev.wesleydonk.mcp.server.McpServerConfig
import dev.wesleydonk.mcp.server.McpServerRunner
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.net.HttpURLConnection
import java.net.URL

/**
 * Instrumented smoke test: starts McpServerRunner with LogcatTool on a real device/emulator,
 * calls the logcat_tail tool via HTTP, and asserts a valid MCP result is returned.
 */
@RunWith(AndroidJUnit4::class)
class McpEndToEndTest {

    private companion object {
        const val PORT = 18383
    }

    private lateinit var runner: McpServerRunner

    @Before
    fun startServer() {
        val config = McpServerConfig.Builder().apply {
            serverName = "instrumented-test"
            port = PORT
            addTool(LogcatTool())
        }.build()
        runner = McpServerRunner(config)
        runner.start()
        Thread.sleep(1500)
    }

    @After
    fun stopServer() {
        runner.stop()
    }

    @Test
    fun logcatTailToolReturnsOutput() {
        val sessionId = initialize()
        sendInitializedNotification(sessionId)

        val response = callTool(
            sessionId = sessionId,
            toolName = "logcat_tail",
            argsJson = """{"lines":10}""",
        )

        assertTrue("Expected JSON-RPC result, got: $response", response.contains("\"result\""))
        assertFalse("Expected no error, got: $response", response.contains("\"error\""))
    }

    private fun initialize(): String {
        val body = """{"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2024-11-05","capabilities":{},"clientInfo":{"name":"instrumented-test","version":"0.0.1"}}}"""
        val conn = openConnection(sessionId = null, body = body)
        conn.inputStream.use { it.readBytes() }  // consume body to complete the exchange
        return findHeader(conn, "Mcp-Session-Id")
    }

    private fun sendInitializedNotification(sessionId: String) {
        val body = """{"jsonrpc":"2.0","method":"notifications/initialized"}"""
        val conn = openConnection(sessionId = sessionId, body = body)
        try {
            conn.inputStream.use { it.readBytes() }
        } catch (_: Exception) {
            // 202 Accepted may have an empty body; safe to ignore
        }
    }

    private fun callTool(sessionId: String, toolName: String, argsJson: String): String {
        val body = """{"jsonrpc":"2.0","id":2,"method":"tools/call","params":{"name":"$toolName","arguments":$argsJson}}"""
        val conn = openConnection(sessionId = sessionId, body = body)
        val raw = conn.inputStream.use { it.bufferedReader().readText() }
        return parseResponseBody(raw)
    }

    private fun openConnection(sessionId: String?, body: String): HttpURLConnection {
        val conn = URL("http://localhost:$PORT/mcp").openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("Content-Type", "application/json")
        conn.setRequestProperty("Accept", "application/json, text/event-stream")
        sessionId?.let { conn.setRequestProperty("Mcp-Session-Id", it) }
        conn.doOutput = true
        conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        // Trigger the HTTP exchange so response headers are populated.
        check(conn.responseCode in 200..299) { "Unexpected HTTP ${conn.responseCode}" }
        return conn
    }

    private fun findHeader(conn: HttpURLConnection, name: String): String {
        var i = 1
        while (true) {
            val key = conn.getHeaderFieldKey(i) ?: break
            if (key.equals(name, ignoreCase = true)) return conn.getHeaderField(i)
            i++
        }
        return ""
    }

    // Handle both plain JSON and SSE-wrapped JSON (data: {...}).
    private fun parseResponseBody(raw: String): String =
        raw.lineSequence()
            .firstOrNull { it.startsWith("data: ") }
            ?.removePrefix("data: ")
            ?: raw
}
