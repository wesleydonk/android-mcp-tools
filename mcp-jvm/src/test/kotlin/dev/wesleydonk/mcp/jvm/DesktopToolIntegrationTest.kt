package dev.wesleydonk.mcp.jvm

import dev.wesleydonk.mcp.tools.stringOrNull
import dev.wesleydonk.mcp.tools.toolArguments
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.modelcontextprotocol.kotlin.sdk.client.mcpStreamableHttp
import io.modelcontextprotocol.kotlin.sdk.types.CallToolRequest
import io.modelcontextprotocol.kotlin.sdk.types.CallToolResult
import io.modelcontextprotocol.kotlin.sdk.types.TextContent
import java.net.ServerSocket
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * End-to-end check of the desktop wiring: a tool registered through [jvmMcpConfig] and
 * served by [McpServerHost] is discoverable and callable by a real MCP client speaking
 * streamable HTTP — the same path an agent takes when it connects to a desktop app.
 */
class DesktopToolIntegrationTest {

    private class EchoTool : JvmMcpTool {
        override val name = "echo"
        override val description = "Returns the message it was given."
        override val arguments = toolArguments { string("message", "Text to echo back.") }

        override suspend fun handle(request: CallToolRequest): CallToolResult {
            val message = request.stringOrNull("message") ?: "<missing>"
            return CallToolResult(content = listOf(TextContent(text = "echo: $message")))
        }
    }

    @Test
    fun `a client retrieves a tool result from the running host`() = runBlocking {
        val port = ServerSocket(0).use { it.localPort }
        val host = McpServerHost(
            jvmMcpConfig {
                serverName = "desktop-sample"
                this.port = port
                addJvmTool(EchoTool())
            },
        )
        host.start()

        try {
            HttpClient(CIO).use { http ->
                val client = http.mcpStreamableHttp("http://127.0.0.1:$port/mcp")
                try {
                    val names = client.listTools().tools.map { it.name }
                    assertTrue("echo" in names, "expected echo in $names")

                    val result = client.callTool("echo", mapOf("message" to "hello desktop"))
                    val text = (result.content.firstOrNull() as? TextContent)?.text
                    assertEquals("echo: hello desktop", text)
                } finally {
                    client.close()
                }
            }
        } finally {
            host.stop()
        }
    }
}
