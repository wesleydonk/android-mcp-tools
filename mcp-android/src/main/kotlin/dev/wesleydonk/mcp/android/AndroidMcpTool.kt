package dev.wesleydonk.mcp.android

import android.content.Context
import dev.wesleydonk.mcp.tools.ToolArguments
import io.modelcontextprotocol.kotlin.sdk.types.CallToolRequest
import io.modelcontextprotocol.kotlin.sdk.types.CallToolResult

interface AndroidMcpTool {
    val name: String
    val description: String
    val arguments: ToolArguments? get() = null
    suspend fun handle(context: Context, request: CallToolRequest): CallToolResult
}
