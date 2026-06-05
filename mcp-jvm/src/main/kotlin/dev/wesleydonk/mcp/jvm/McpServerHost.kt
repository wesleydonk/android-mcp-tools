package dev.wesleydonk.mcp.jvm

import dev.wesleydonk.mcp.server.McpServerRunner

class McpServerHost(config: JvmMcpServerConfig) {

    private val runner = McpServerRunner(config)

    fun start() {
        runner.start()
        Runtime.getRuntime().addShutdownHook(Thread { runner.stop() })
    }

    fun stop() {
        runner.stop()
    }

    fun startAndAwait() {
        start()
        Thread.currentThread().join()
    }
}
