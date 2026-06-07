package dev.wesleydonk.mcp.sample.metro.service

import android.content.Context
import dev.wesleydonk.mcp.android.AndroidMcpServerConfig
import dev.wesleydonk.mcp.android.androidMcpConfig
import dev.wesleydonk.mcp.android.service.McpService
import dev.wesleydonk.mcp.android.tools.LogcatTool
import dev.wesleydonk.mcp.sample.metro.AppGraph
import dev.wesleydonk.mcp.sample.metro.AppGraphProvider

class SampleMcpService : McpService() {

    override fun buildConfig(context: Context): AndroidMcpServerConfig =
        androidMcpConfig(context) {
            serverName = "sample-android-metro"
            addTool(LogcatTool())
            val graph = (context.applicationContext as AppGraphProvider<AppGraph>).appGraph
            addAndroidTools(graph.mcpTools)
        }
}
