package dev.wesleydonk.mcp.android

import android.content.Context
import io.modelcontextprotocol.kotlin.sdk.types.CallToolRequest
import io.modelcontextprotocol.kotlin.sdk.types.CallToolResult

interface AndroidMcpTool {
    val name: String
    val description: String
    suspend fun handle(context: Context, request: CallToolRequest): CallToolResult
}
