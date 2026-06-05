package dev.wesleydonk.mcp.server

import io.ktor.server.cio.CIO
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.routing.routing
import io.modelcontextprotocol.kotlin.sdk.server.Server
import io.modelcontextprotocol.kotlin.sdk.server.ServerOptions
import io.modelcontextprotocol.kotlin.sdk.server.mcp
import io.modelcontextprotocol.kotlin.sdk.types.Implementation
import io.modelcontextprotocol.kotlin.sdk.types.ServerCapabilities

class McpServerRunner(private val config: McpServerConfig) {

    private var engine: EmbeddedServer<*, *>? = null

    fun start() {
        val server = buildServer()
        engine = embeddedServer(CIO, port = config.port) {
            routing {
                mcp("/mcp") { server }
            }
        }.also { it.start(wait = false) }
    }

    fun stop() {
        engine?.stop(gracePeriodMillis = 500L, timeoutMillis = 1000L)
        engine = null
    }

    private fun buildServer(): Server {
        val server = Server(
            serverInfo = Implementation(
                name = config.serverName,
                version = config.serverVersion,
            ),
            options = ServerOptions(
                capabilities = ServerCapabilities(
                    tools = ServerCapabilities.Tools(listChanged = true),
                ),
            ),
        )
        config.tools.forEach { it.register(server) }
        return server
    }
}
