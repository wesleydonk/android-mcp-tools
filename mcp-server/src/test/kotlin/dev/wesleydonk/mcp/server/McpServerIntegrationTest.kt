package dev.wesleydonk.mcp.server

import app.cash.turbine.test
import dev.wesleydonk.mcp.tools.McpTool
import io.modelcontextprotocol.kotlin.sdk.ExperimentalMcpApi
import io.modelcontextprotocol.kotlin.sdk.client.Client
import io.modelcontextprotocol.kotlin.sdk.server.Server
import io.modelcontextprotocol.kotlin.sdk.server.ServerOptions
import io.modelcontextprotocol.kotlin.sdk.server.ServerSession
import io.modelcontextprotocol.kotlin.sdk.testing.ChannelTransport
import io.modelcontextprotocol.kotlin.sdk.types.CallToolResult
import io.modelcontextprotocol.kotlin.sdk.types.Implementation
import io.modelcontextprotocol.kotlin.sdk.types.ServerCapabilities
import io.modelcontextprotocol.kotlin.sdk.types.TextContent
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalMcpApi::class)
class McpServerIntegrationTest {

    private fun buildServer(config: McpServerConfig): Server {
        val server = Server(
            serverInfo = Implementation(
                name = config.serverName,
                version = config.serverVersion,
            ),
            options = ServerOptions(
                capabilities = ServerCapabilities(
                    tools = ServerCapabilities.Tools(listChanged = true),
                ),
            ),
        )
        config.tools.forEach { it.register(server) }
        return server
    }

    private suspend fun withConnectedPair(
        config: McpServerConfig,
        block: suspend (client: Client, session: ServerSession) -> Unit,
    ) {
        val (clientTransport, serverTransport) = ChannelTransport.createLinkedPair()
        val server = buildServer(config)
        val client = Client(clientInfo = Implementation(name = "test-client", version = "0.0.1"))

        // createSession and client.connect perform the MCP handshake; run concurrently.
        var session: ServerSession? = null
        coroutineScope {
            launch { session = server.createSession(serverTransport) }
            client.connect(clientTransport)
        }

        try {
            block(client, session!!)
        } finally {
            client.close()
            session?.close()
            server.close()
        }
    }

    @Test
    fun `server with no tools reports empty tool list`() = runTest {
        val config = McpServerConfig.Builder().build()
        withConnectedPair(config) { client, _ ->
            val result = client.listTools()
            assertTrue(result.tools.isEmpty())
        }
    }

    @Test
    fun `registered tools are discoverable via listTools`() = runTest {
        val fakeTool = McpTool { server ->
            server.addTool(name = "fake_tool", description = "A fake tool for testing") {
                CallToolResult(content = listOf(TextContent(text = "ok")))
            }
        }

        val config = McpServerConfig.Builder().addTool(fakeTool).build()

        withConnectedPair(config) { client, _ ->
            val names = client.listTools().tools.map { it.name }
            assertTrue("fake_tool" in names)
        }
    }

    @Test
    fun `multiple tools from one McpTool registration are all visible`() = runTest {
        val multiTool = McpTool { server ->
            server.addTool("tool_alpha", "first") {
                CallToolResult(content = listOf(TextContent(text = "alpha")))
            }
            server.addTool("tool_beta", "second") {
                CallToolResult(content = listOf(TextContent(text = "beta")))
            }
        }

        val config = McpServerConfig.Builder().addTool(multiTool).build()

        withConnectedPair(config) { client, _ ->
            val names = client.listTools().tools.map { it.name }
            assertTrue("tool_alpha" in names)
            assertTrue("tool_beta" in names)
        }
    }

    @Test
    fun `callTool returns the result produced by the registered handler`() = runTest {
        val echoTool = McpTool { server ->
            server.addTool("echo", "echoes input") { request ->
                val msg = request.arguments?.get("msg")?.toString() ?: "nothing"
                CallToolResult(content = listOf(TextContent(text = msg)))
            }
        }

        val config = McpServerConfig.Builder().addTool(echoTool).build()

        withConnectedPair(config) { client, _ ->
            val result = client.callTool("echo", mapOf("msg" to "hello"))
            val text = (result.content.firstOrNull() as? TextContent)?.text
            assertEquals("\"hello\"", text)
        }
    }

    @Test
    fun `sequential callTool invocations each produce correct results`() = runTest {
        val counterTool = McpTool { server ->
            var count = 0
            server.addTool("counter", "increments and returns") {
                CallToolResult(content = listOf(TextContent(text = (++count).toString())))
            }
        }

        val config = McpServerConfig.Builder().addTool(counterTool).build()

        withConnectedPair(config) { client, _ ->
            // Turbine lets us assert each emission from a repeated-call flow in sequence.
            flow {
                repeat(3) { emit(client.callTool("counter", emptyMap())) }
            }.test {
                val texts = (1..3).map {
                    (awaitItem().content.firstOrNull() as? TextContent)?.text
                }
                assertEquals(listOf("1", "2", "3"), texts)
                awaitComplete()
            }
        }
    }
}
