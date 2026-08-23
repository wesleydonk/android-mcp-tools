package dev.wesleydonk.mcp.server

import dev.wesleydonk.mcp.tools.McpTool

interface McpServerConfig {
    val serverName: String
    val serverVersion: String
    val host: String
    val port: Int
    val tools: List<McpTool>

    companion object {
        const val DEFAULT_PORT = 8383

        /**
         * Loopback only. The server is reachable from the same machine (or, on Android,
         * from `adb forward`, which connects to the device's loopback) and from nowhere
         * else. Set [Builder.host] to `0.0.0.0` to expose it on the local network —
         * an explicit opt-in, since every registered tool becomes callable by anyone
         * who can route to the port.
         */
        const val DEFAULT_HOST = "127.0.0.1"
    }

    open class Builder {
        var serverName: String = "android-mcp"
        var serverVersion: String = "1.0.0"
        var host: String = DEFAULT_HOST
        var port: Int = DEFAULT_PORT
        private val _tools: MutableList<McpTool> = mutableListOf()

        open fun addTool(tool: McpTool): Builder = apply { _tools.add(tool) }

        protected fun getTools(): List<McpTool> = _tools.toList()

        open fun build(): McpServerConfig = McpServerConfigImpl(
            serverName = serverName,
            serverVersion = serverVersion,
            host = host,
            port = port,
            tools = getTools(),
        )
    }
}

private data class McpServerConfigImpl(
    override val serverName: String,
    override val serverVersion: String,
    override val host: String,
    override val port: Int,
    override val tools: List<McpTool>,
) : McpServerConfig
