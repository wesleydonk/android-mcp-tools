package dev.wesleydonk.mcp.sample.metro

import dev.wesleydonk.mcp.android.AndroidMcpTool
import dev.zacsweers.metro.DependencyGraph

@DependencyGraph(AppScope::class)
interface AppGraph {
    val mcpTools: Set<AndroidMcpTool>
}
