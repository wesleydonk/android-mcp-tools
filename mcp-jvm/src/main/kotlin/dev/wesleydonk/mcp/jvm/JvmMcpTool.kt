package dev.wesleydonk.mcp.jvm

import io.modelcontextprotocol.kotlin.sdk.types.CallToolRequest
import io.modelcontextprotocol.kotlin.sdk.types.CallToolResult

interface JvmMcpTool {
    val name: String
    val description: String
    suspend fun handle(request: CallToolRequest): CallToolResult
}
