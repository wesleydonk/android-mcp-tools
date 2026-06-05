package dev.wesleydonk.mcp.jvm

import io.modelcontextprotocol.kotlin.sdk.CallToolRequest
import io.modelcontextprotocol.kotlin.sdk.CallToolResult

interface JvmMcpTool {
    val name: String
    val description: String
    suspend fun handle(request: CallToolRequest): CallToolResult
}
