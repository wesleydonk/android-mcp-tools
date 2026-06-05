package dev.wesleydonk.mcp.tools

import io.modelcontextprotocol.kotlin.sdk.server.Server

fun interface McpTool {
    fun register(server: Server)
}
