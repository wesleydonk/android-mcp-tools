package dev.wesleydonk.mcp.server

import dev.wesleydonk.mcp.tools.McpTool
import io.modelcontextprotocol.kotlin.sdk.server.Server
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class McpServerConfigTest {

    @Test
    fun `builder defaults match expected values`() {
        val config = McpServerConfig.Builder().build()

        assertEquals("android-mcp", config.serverName)
        assertEquals("1.0.0", config.serverVersion)
        assertEquals(McpServerConfig.DEFAULT_HOST, config.host)
        assertEquals(McpServerConfig.DEFAULT_PORT, config.port)
        assertTrue(config.tools.isEmpty())
    }

    @Test
    fun `builder applies custom values`() {
        val config = McpServerConfig.Builder()
            .apply {
                serverName = "test-server"
                serverVersion = "2.0.0"
                host = "0.0.0.0"
                port = 9090
            }
            .build()

        assertEquals("test-server", config.serverName)
        assertEquals("2.0.0", config.serverVersion)
        assertEquals("0.0.0.0", config.host)
        assertEquals(9090, config.port)
    }

    @Test
    fun `default host is loopback only`() {
        assertEquals("127.0.0.1", McpServerConfig.DEFAULT_HOST)
    }

    @Test
    fun `addTool accumulates tools in order`() {
        val first = McpTool { }
        val second = McpTool { }

        val config = McpServerConfig.Builder()
            .addTool(first)
            .addTool(second)
            .build()

        assertEquals(2, config.tools.size)
        assertSame(first, config.tools[0])
        assertSame(second, config.tools[1])
    }

    @Test
    fun `addTool returns builder for chaining`() {
        val builder = McpServerConfig.Builder()
        val returned = builder.addTool(McpTool { })
        assertSame(builder, returned)
    }

    @Test
    fun `build produces independent snapshot of tools`() {
        val builder = McpServerConfig.Builder().addTool(McpTool { })
        val first = builder.build()
        builder.addTool(McpTool { })
        val second = builder.build()

        assertEquals(1, first.tools.size)
        assertEquals(2, second.tools.size)
    }
}
