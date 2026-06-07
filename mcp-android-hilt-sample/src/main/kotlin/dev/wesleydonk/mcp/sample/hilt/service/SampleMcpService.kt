package dev.wesleydonk.mcp.sample.hilt.service

import android.content.Context
import dagger.hilt.android.AndroidEntryPoint
import dev.wesleydonk.mcp.android.AndroidMcpServerConfig
import dev.wesleydonk.mcp.android.AndroidMcpTool
import dev.wesleydonk.mcp.android.androidMcpConfig
import dev.wesleydonk.mcp.android.service.McpService
import dev.wesleydonk.mcp.android.tools.LogcatTool
import javax.inject.Inject

@AndroidEntryPoint
class SampleMcpService : McpService() {

    @Inject
    lateinit var tools: @JvmSuppressWildcards Set<AndroidMcpTool>

    override fun buildConfig(context: Context): AndroidMcpServerConfig =
        androidMcpConfig(context) {
            serverName = "sample-android-hilt"
            addTool(LogcatTool())
            addAndroidTools(tools)
        }
}
