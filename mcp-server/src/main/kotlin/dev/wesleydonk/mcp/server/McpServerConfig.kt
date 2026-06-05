package dev.wesleydonk.mcp.server

import dev.wesleydonk.mcp.tools.McpTool

interface McpServerConfig {
    val serverName: String
    val serverVersion: String
    val port: Int
    val tools: List<McpTool>

    companion object {
        const val DEFAULT_PORT = 8383
    }

    open class Builder {
        var serverName: String = "android-mcp"
        var serverVersion: String = "1.0.0"
        var port: Int = DEFAULT_PORT
        private val _tools: MutableList<McpTool> = mutableListOf()

        open fun addTool(tool: McpTool): Builder = apply { _tools.add(tool) }

        protected fun getTools(): List<McpTool> = _tools.toList()

        open fun build(): McpServerConfig = McpServerConfigImpl(
            serverName = serverName,
            serverVersion = serverVersion,
            port = port,
            tools = getTools(),
        )
    }
}

private data class McpServerConfigImpl(
    override val serverName: String,
    override val serverVersion: String,
    override val port: Int,
    override val tools: List<McpTool>,
) : McpServerConfig
