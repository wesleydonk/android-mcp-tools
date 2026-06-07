package dev.wesleydonk.mcp.sample.hilt.tools

import android.content.Context
import dev.wesleydonk.mcp.android.AndroidMcpTool
import dev.wesleydonk.mcp.sample.hilt.McpToolTracker
import io.modelcontextprotocol.kotlin.sdk.types.CallToolRequest
import io.modelcontextprotocol.kotlin.sdk.types.CallToolResult
import io.modelcontextprotocol.kotlin.sdk.types.TextContent
import kotlinx.coroutines.delay
import javax.inject.Inject

class PackageNameTool @Inject constructor(
    private val tracker: McpToolTracker,
) : AndroidMcpTool {

    override val name = "package_name"
    override val description = "Returns the package name of the app after a 5-second delay."

    override suspend fun handle(context: Context, request: CallToolRequest): CallToolResult {
        tracker.start(name)
        try {
            delay(5_000)
            return CallToolResult(content = listOf(TextContent(text = context.packageName)))
        } finally {
            tracker.stop(name)
        }
    }
}
