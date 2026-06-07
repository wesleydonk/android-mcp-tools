package dev.wesleydonk.mcp.sample

import android.app.Application
import android.content.Intent
import dev.wesleydonk.mcp.sample.service.SampleMcpService
import dev.zacsweers.metro.createGraph

class SampleApplication : Application(), AppGraphProvider<AppGraph> {

    override val appGraph: AppGraph by lazy { createGraph() }

    override fun onCreate() {
        super.onCreate()
        startForegroundService(Intent(this, SampleMcpService::class.java))
    }
}
