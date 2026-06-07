package dev.wesleydonk.mcp.android

import android.content.Context
import dev.wesleydonk.mcp.server.McpServerConfig
import dev.wesleydonk.mcp.tools.McpTool
import dev.wesleydonk.mcp.tools.ToolArguments
import io.modelcontextprotocol.kotlin.sdk.types.CallToolRequest
import io.modelcontextprotocol.kotlin.sdk.types.CallToolResult
import io.modelcontextprotocol.kotlin.sdk.types.ToolSchema

class AndroidMcpServerConfig private constructor(
    delegate: McpServerConfig,
) : McpServerConfig by delegate {

    class Builder(private val context: Context) : McpServerConfig.Builder() {

        fun addTool(
            name: String,
            description: String,
            arguments: ToolArguments? = null,
            handler: suspend (Context, CallToolRequest) -> CallToolResult,
        ): Builder = apply {
            addTool(McpTool { server ->
                server.addTool(
                    name = name,
                    description = description,
                    inputSchema = arguments?.toToolSchema() ?: ToolSchema(),
                ) { request ->
                    handler(context, request)
                }
            })
        }

        fun addAndroidTool(tool: AndroidMcpTool): Builder = apply {
            addTool(McpTool { server ->
                server.addTool(
                    name = tool.name,
                    description = tool.description,
                    inputSchema = tool.arguments?.toToolSchema() ?: ToolSchema(),
                ) { request ->
                    tool.handle(context, request)
                }
            })
        }

        fun addAndroidTools(tools: Collection<AndroidMcpTool>): Builder = apply {
            tools.forEach { addAndroidTool(it) }
        }

        override fun build(): AndroidMcpServerConfig =
            AndroidMcpServerConfig(super.build())
    }
}

fun androidMcpConfig(
    context: Context,
    block: AndroidMcpServerConfig.Builder.() -> Unit,
): AndroidMcpServerConfig =
    AndroidMcpServerConfig.Builder(context.applicationContext).apply(block).build()
