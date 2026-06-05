package dev.wesleydonk.mcp.android.tools

import io.modelcontextprotocol.kotlin.sdk.ExperimentalMcpApi
import io.modelcontextprotocol.kotlin.sdk.client.Client
import io.modelcontextprotocol.kotlin.sdk.server.Server
import io.modelcontextprotocol.kotlin.sdk.server.ServerOptions
import io.modelcontextprotocol.kotlin.sdk.server.ServerSession
import io.modelcontextprotocol.kotlin.sdk.testing.ChannelTransport
import io.modelcontextprotocol.kotlin.sdk.types.Implementation
import io.modelcontextprotocol.kotlin.sdk.types.ServerCapabilities
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalMcpApi::class)
class LogcatToolTest {

    private suspend fun withLogcatServer(block: suspend (Client) -> Unit) {
        val (clientTransport, serverTransport) = ChannelTransport.createLinkedPair()

        val server = Server(
            serverInfo = Implementation(name = "test", version = "0"),
            options = ServerOptions(
                capabilities = ServerCapabilities(tools = ServerCapabilities.Tools(listChanged = true))
            ),
        )
        LogcatTool().register(server)

        val client = Client(clientInfo = Implementation(name = "test-client", version = "0"))

        var session: ServerSession? = null
        coroutineScope {
            launch { session = server.createSession(serverTransport) }
            client.connect(clientTransport)
        }

        try {
            block(client)
        } finally {
            client.close()
            session?.close()
            server.close()
        }
    }

    @Test
    fun `LogcatTool registers logcat_tail and logcat_clear`() = runTest {
        withLogcatServer { client ->
            val names = client.listTools().tools.map { it.name }
            assertTrue("logcat_tail" in names, "expected logcat_tail, got: $names")
            assertTrue("logcat_clear" in names, "expected logcat_clear, got: $names")
        }
    }

    @Test
    fun `logcat_tail tool has a non-empty description`() = runTest {
        withLogcatServer { client ->
            val tool = client.listTools().tools.first { it.name == "logcat_tail" }
            assertTrue(tool.description?.isNotBlank() == true)
        }
    }
}
