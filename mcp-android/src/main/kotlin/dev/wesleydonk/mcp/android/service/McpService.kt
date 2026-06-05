package dev.wesleydonk.mcp.android.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import dev.wesleydonk.mcp.android.AndroidMcpServerConfig
import dev.wesleydonk.mcp.android.androidMcpConfig
import dev.wesleydonk.mcp.server.McpServerRunner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

abstract class McpService : Service(), DefaultLifecycleObserver {

    private var runner: McpServerRunner? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    open fun buildConfig(context: android.content.Context): AndroidMcpServerConfig =
        androidMcpConfig(context) {}

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        check(applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            "McpService must not run in non-debuggable (production) builds."
        }
        startForegroundWithNotification()
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
        return START_NOT_STICKY
    }

    override fun onStart(owner: LifecycleOwner) = startMcpServer()

    override fun onStop(owner: LifecycleOwner) = stopMcpServer()

    override fun onDestroy() {
        stopMcpServer()
        ProcessLifecycleOwner.get().lifecycle.removeObserver(this)
        serviceScope.cancel()
        super<Service>.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startMcpServer() {
        val config = buildConfig(applicationContext)
        runner = McpServerRunner(config).also { it.start() }
    }

    private fun stopMcpServer() {
        val current = runner ?: return
        runner = null
        serviceScope.launch(Dispatchers.IO) {
            current.stop()
        }
    }

    private fun startForegroundWithNotification() {
        val channelId = "mcp_service"
        val manager = getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(channelId) == null) {
            manager.createNotificationChannel(
                NotificationChannel(channelId, "MCP Server", NotificationManager.IMPORTANCE_LOW),
            )
        }
        val notification = Notification.Builder(this, channelId)
            .setContentTitle("MCP Server running")
            .setSmallIcon(android.R.drawable.ic_menu_share)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private companion object {
        const val NOTIFICATION_ID = 0x4D4350 // "MCP" in hex
    }
}
