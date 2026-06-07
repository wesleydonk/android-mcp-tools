package dev.wesleydonk.mcp.android.tools

import dev.wesleydonk.mcp.tools.McpTool
import dev.wesleydonk.mcp.tools.intOrNull
import dev.wesleydonk.mcp.tools.stringOrNull
import dev.wesleydonk.mcp.tools.toolArguments
import io.modelcontextprotocol.kotlin.sdk.server.Server
import io.modelcontextprotocol.kotlin.sdk.types.CallToolResult
import io.modelcontextprotocol.kotlin.sdk.types.TextContent

class LogcatTool : McpTool {

    override fun register(server: Server) {
        registerLogcatTail(server)
        registerLogcatClear(server)
    }

    private fun registerLogcatTail(server: Server) {
        val schema = toolArguments {
            int("lines", description = "Number of lines to tail (1–2000, default 100)", required = false)
            string("tag", description = "Logcat tag filter", required = false)
            string(
                "level",
                description = "Log level filter",
                required = false,
                enum = listOf("V", "D", "I", "W", "E"),
            )
        }

        server.addTool(
            name = "logcat_tail",
            description = "Returns last N lines from logcat. Supports optional tag and log level filters. Max 2000 lines.",
            inputSchema = schema.toToolSchema(),
        ) { request ->
            val lines = request.intOrNull("lines")?.coerceIn(1, 2000) ?: 100
            val tag = request.stringOrNull("tag")
            val level = request.stringOrNull("level")

            val command = buildList {
                add("logcat")
                add("-t")
                add(lines.toString())
                add("-d")
                when {
                    tag != null -> {
                        add("$tag:${level ?: "V"}")
                        add("*:S")
                    }
                    level != null -> add("*:$level")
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
