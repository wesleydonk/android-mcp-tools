package dev.wesleydonk.mcp.sample.desktop

import dev.wesleydonk.mcp.jvm.JvmMcpTool
import dev.wesleydonk.mcp.jvm.McpServerHost
import dev.wesleydonk.mcp.jvm.jvmMcpConfig
import dev.wesleydonk.mcp.server.McpServerConfig
import dev.wesleydonk.mcp.tools.stringOrNull
import dev.wesleydonk.mcp.tools.toolArguments
import io.modelcontextprotocol.kotlin.sdk.types.CallToolRequest
import io.modelcontextprotocol.kotlin.sdk.types.CallToolResult
import io.modelcontextprotocol.kotlin.sdk.types.TextContent

/** Echoes the message back, tagged with the PID of the process that served it. */
class EchoTool : JvmMcpTool {

    override val name = "echo"
    override val description = "Returns the message it was given, tagged with the server's PID."
    override val arguments = toolArguments {
        string("message", "Text to echo back.")
    }

    override suspend fun handle(request: CallToolRequest): CallToolResult {
        val message = request.stringOrNull("message")
            ?: return CallToolResult(
                content = listOf(TextContent(text = "Missing required argument: message")),
                isError = true,
            )
        val pid = ProcessHandle.current().pid()
        return CallToolResult(content = listOf(TextContent(text = "echo: $message (pid=$pid)")))
    }
}

fun main(args: Array<String>) {
    val port = args.firstOrNull { it.startsWith("--port=") }
        ?.substringAfter('=')
        ?.toIntOrNull()
        ?: McpServerConfig.DEFAULT_PORT

    val host = McpServerHost(
        jvmMcpConfig {
            serverName = "mcp-desktop-sample"
            this.port = port
            addJvmTool(EchoTool())
        },
    )

    println("MCP server listening on http://127.0.0.1:$port/mcp")
    host.startAndAwait()
}
