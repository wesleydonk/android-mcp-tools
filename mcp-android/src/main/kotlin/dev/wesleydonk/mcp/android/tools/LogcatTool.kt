package dev.wesleydonk.mcp.android.tools

import dev.wesleydonk.mcp.tools.McpTool
import io.modelcontextprotocol.kotlin.sdk.server.Server
import io.modelcontextprotocol.kotlin.sdk.types.CallToolResult
import io.modelcontextprotocol.kotlin.sdk.types.TextContent
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

class LogcatTool : McpTool {

    override fun register(server: Server) {
        registerLogcatTail(server)
        registerLogcatClear(server)
    }

    private fun registerLogcatTail(server: Server) {
        server.addTool(
            name = "logcat_tail",
            description = "Returns last N lines from logcat. Supports optional tag and log level filters. Max 2000 lines.",
        ) { request ->
            val lines = request.arguments
                ?.get("lines")?.jsonPrimitive?.intOrNull
                ?.coerceIn(1, 2000)
                ?: 100
            val tag = request.arguments?.get("tag")?.jsonPrimitive?.contentOrNull
            val level = request.arguments?.get("level")?.jsonPrimitive?.contentOrNull

            val command = buildList {
                add("logcat")
                add("-t")
                add(lines.toString())
                add("-d")
                if (tag != null) {
                    val levelChar = level ?: "V"
                    add("$tag:$levelChar")
                    add("*:S")
                }
            }

            val output = runCatching {
                Runtime.getRuntime()
                    .exec(command.toTypedArray())
                    .inputStream
                    .bufferedReader()
                    .readText()
            }.getOrElse { e -> "Error reading logcat: ${e.message}" }

            CallToolResult(content = listOf(TextContent(text = output)))
        }
    }

    private fun registerLogcatClear(server: Server) {
        server.addTool(
            name = "logcat_clear",
            description = "Clears the logcat ring buffer.",
        ) { _ ->
            runCatching { Runtime.getRuntime().exec(arrayOf("logcat", "-c")).waitFor() }
            CallToolResult(content = listOf(TextContent(text = "Logcat cleared.")))
        }
    }
}
