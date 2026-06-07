package dev.wesleydonk.mcp.sample.hilt

import android.app.Application
import android.content.Intent
import dagger.hilt.android.HiltAndroidApp
import dev.wesleydonk.mcp.sample.hilt.service.SampleMcpService

@HiltAndroidApp
class HiltApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        startForegroundService(Intent(this, SampleMcpService::class.java))
    }
}
