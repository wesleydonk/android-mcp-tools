package dev.wesleydonk.mcp.jvm

import dev.wesleydonk.mcp.server.McpServerRunner

class McpServerHost(config: JvmMcpServerConfig) {

    private val runner = McpServerRunner(config)
    private val shutdownHook = Thread { stop() }
    private var running = false

    @Synchronized
    fun start() {
        if (running) return
        Runtime.getRuntime().addShutdownHook(shutdownHook)
        runner.start()
        running = true
    }

    @Synchronized
    fun stop() {
        if (!running) return
        running = false
        runner.stop()
        // Throws when the JVM is already shutting down — in that case this call came
        // from the hook itself and there is nothing left to deregister.
        runCatching { Runtime.getRuntime().removeShutdownHook(shutdownHook) }
    }

    fun startAndAwait() {
        start()
        Thread.currentThread().join()
    }
}
