package dev.wesleydonk.mcp.sample.service

import android.content.Context
import dev.wesleydonk.mcp.android.AndroidMcpServerConfig
import dev.wesleydonk.mcp.android.androidMcpConfig
import dev.wesleydonk.mcp.android.service.McpService
import dev.wesleydonk.mcp.sample.AppGraph
import dev.wesleydonk.mcp.sample.AppGraphProvider
import dev.wesleydonk.mcp.android.tools.LogcatTool

class SampleMcpService : McpService() {

    override fun buildConfig(context: Context): AndroidMcpServerConfig =
        androidMcpConfig(context) {
            serverName = "sample-android-app"
            addTool(LogcatTool())
            val graph = (context.applicationContext as AppGraphProvider<AppGraph>).appGraph
            addAndroidTools(graph.mcpTools)
        }
}
