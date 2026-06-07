package dev.wesleydonk.mcp.jvm

import dev.wesleydonk.mcp.tools.ToolArguments
import io.modelcontextprotocol.kotlin.sdk.types.CallToolRequest
import io.modelcontextprotocol.kotlin.sdk.types.CallToolResult

interface JvmMcpTool {
    val name: String
    val description: String
    val arguments: ToolArguments? get() = null
    suspend fun handle(request: CallToolRequest): CallToolResult
}
