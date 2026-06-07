package dev.wesleydonk.mcp.sample.hilt

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class McpToolTracker @Inject constructor() {
    private val _activeTools = MutableStateFlow<List<String>>(emptyList())
    val activeTools: StateFlow<List<String>> = _activeTools.asStateFlow()

    fun start(toolName: String) {
        _activeTools.update { it + toolName }
    }

    fun stop(toolName: String) {
        _activeTools.update { it - toolName }
    }
}
