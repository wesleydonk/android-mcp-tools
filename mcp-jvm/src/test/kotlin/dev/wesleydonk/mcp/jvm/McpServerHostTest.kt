package dev.wesleydonk.mcp.jvm

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.request.get
import java.net.ServerSocket
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class McpServerHostTest {

    private fun freePort(): Int = ServerSocket(0).use { it.localPort }

    private fun host(port: Int): McpServerHost =
        McpServerHost(jvmMcpConfig { this.port = port })

    @Test
    fun `start serves on the configured port and stop releases it`() = runTest {
        val port = freePort()
        val host = host(port)
        host.start()

        try {
            HttpClient(CIO).use { client ->
                assertNotNull(client.get("http://127.0.0.1:$port/mcp").status)
            }
        } finally {
            host.stop()
        }

        assertTrue(awaitPortFree(port), "port $port still bound after stop()")
    }

    @Test
    fun `repeated start is a no-op so a single stop shuts the server down`() = runTest {
        val port = freePort()
        val host = host(port)

        host.start()
        host.start()
        host.stop()

        assertTrue(awaitPortFree(port), "port $port still bound after stop()")
    }

    @Test
    fun `stop before start and repeated stop are harmless`() {
        val host = host(freePort())

        host.stop()
        host.start()
        host.stop()
        host.stop()
    }

    @Test
    fun `host can be started again after being stopped`() = runTest {
        val port = freePort()
        val host = host(port)

        repeat(2) {
            host.start()
            HttpClient(CIO).use { client ->
                assertNotNull(client.get("http://127.0.0.1:$port/mcp").status)
            }
            host.stop()
            assertTrue(awaitPortFree(port), "port $port still bound after stop()")
        }
    }

    private fun awaitPortFree(port: Int, timeoutMillis: Long = 5_000L): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMillis
        while (System.currentTimeMillis() < deadline) {
            if (runCatching { ServerSocket(port).close() }.isSuccess) return true
            Thread.sleep(50L)
        }
        return false
    }
}
