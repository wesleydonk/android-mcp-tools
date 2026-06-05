package dev.wesleydonk.mcp.server

import io.ktor.server.cio.CIO
import io.ktor.server.engine.ApplicationEngine
import io.ktor.server.engine.embeddedServer
import io.modelcontextprotocol.kotlin.sdk.ServerOptions
import io.modelcontextprotocol.kotlin.sdk.server.Server
import io.modelcontextprotocol.kotlin.sdk.server.mcp

class McpServerRunner(private val config: McpServerConfig) {

    private var engine: ApplicationEngine? = null

    fun start() {
        val server = buildServer()
        engine = embeddedServer(CIO, port = config.port) {
            mcp { server }
        }.also { it.start(wait = false) }
    }

    fun stop() {
        engine?.stop(gracePeriodMillis = 500L, timeoutMillis = 1000L)
        engine = null
    }

    private fun buildServer(): Server {
        val server = Server(
            serverInfo = io.modelcontextprotocol.kotlin.sdk.Implementation(
                name = config.serverName,
                version = config.serverVersion,
            ),
            options = ServerOptions(),
        )
        config.tools.forEach { it.register(server) }
        return server
    }
}
