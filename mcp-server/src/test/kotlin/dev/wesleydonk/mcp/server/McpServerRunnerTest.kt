package dev.wesleydonk.mcp.server

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.request.get
import java.net.ServerSocket
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class McpServerRunnerTest {

    private fun freePort(): Int = ServerSocket(0).use { it.localPort }

    private fun config(port: Int): McpServerConfig =
        McpServerConfig.Builder()
            .apply { this.port = port }
            .build()

    @Test
    fun `runner binds the configured host and port`() = runTest {
        val port = freePort()
        val runner = McpServerRunner(config(port))
        runner.start()

        try {
            HttpClient(CIO).use { client ->
                // Any HTTP status proves the engine accepted the connection; the MCP
                // endpoint rejects a bare GET without session headers, which is fine here.
                val response = client.get("http://127.0.0.1:$port/mcp")
                assertNotNull(response.status)
            }
        } finally {
            runner.stop()
        }
    }

    @Test
    fun `stop releases the port`() = runTest {
        val port = freePort()
        val runner = McpServerRunner(config(port))
        runner.start()
        runner.stop()

        // The engine stops with a grace period, so the bind may not free instantly.
        assertTrue(awaitPortFree(port), "port $port still bound after stop()")
    }

    @Test
    fun `runner can be restarted on the same port`() = runTest {
        val port = freePort()
        val runner = McpServerRunner(config(port))

        repeat(2) {
            runner.start()
            HttpClient(CIO).use { client ->
                assertNotNull(client.get("http://127.0.0.1:$port/mcp").status)
            }
            runner.stop()
            assertTrue(awaitPortFree(port), "port $port still bound after stop()")
        }
    }

    private fun awaitPortFree(port: Int, timeoutMillis: Long = 5_000L): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMillis
        while (System.currentTimeMillis() < deadline) {
            val free = runCatching { ServerSocket(port).close() }.isSuccess
            if (free) return true
            Thread.sleep(50L)
        }
        return false
    }
}
