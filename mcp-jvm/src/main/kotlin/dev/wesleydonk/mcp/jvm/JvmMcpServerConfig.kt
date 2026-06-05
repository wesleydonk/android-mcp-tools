package dev.wesleydonk.mcp.jvm

import dev.wesleydonk.mcp.server.McpServerConfig
import dev.wesleydonk.mcp.tools.McpTool
import io.modelcontextprotocol.kotlin.sdk.types.CallToolRequest
import io.modelcontextprotocol.kotlin.sdk.types.CallToolResult

class JvmMcpServerConfig private constructor(
    delegate: McpServerConfig,
) : McpServerConfig by delegate {

    class Builder : McpServerConfig.Builder() {

        fun addTool(
            name: String,
            description: String,
            handler: suspend (CallToolRequest) -> CallToolResult,
        ): Builder = apply {
            addTool(McpTool { server ->
                server.addTool(name = name, description = description) { request ->
                    handler(request)
                }
            })
        }

        fun addJvmTool(tool: JvmMcpTool): Builder = apply {
            addTool(McpTool { server ->
                server.addTool(name = tool.name, description = tool.description) { request ->
                    tool.handle(request)
                }
            })
        }

        fun addJvmTools(tools: Collection<JvmMcpTool>): Builder = apply {
            tools.forEach { addJvmTool(it) }
        }

        override fun build(): JvmMcpServerConfig =
            JvmMcpServerConfig(super.build())
    }
}

fun jvmMcpConfig(
    block: JvmMcpServerConfig.Builder.() -> Unit,
): JvmMcpServerConfig =
    JvmMcpServerConfig.Builder().apply(block).build()
