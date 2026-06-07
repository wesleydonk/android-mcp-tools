package dev.wesleydonk.mcp.sample.hilt.tools

import android.content.Context
import android.os.Build
import dev.wesleydonk.mcp.android.AndroidMcpTool
import io.modelcontextprotocol.kotlin.sdk.types.CallToolRequest
import io.modelcontextprotocol.kotlin.sdk.types.CallToolResult
import io.modelcontextprotocol.kotlin.sdk.types.TextContent
import javax.inject.Inject

class AppInfoTool @Inject constructor() : AndroidMcpTool {

    override val name = "app_info"
    override val description =
        "Returns information about the Android app: package name, version, build type, and device details."

    override suspend fun handle(context: Context, request: CallToolRequest): CallToolResult {
        val pm = context.packageManager
        val packageInfo = pm.getPackageInfo(context.packageName, 0)
        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            packageInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            packageInfo.versionCode.toLong()
        }

        val info = buildString {
            appendLine("=== App Info ===")
            appendLine("Package:       ${context.packageName}")
            appendLine("Version name:  ${packageInfo.versionName}")
            appendLine("Version code:  $versionCode")
            appendLine()
            appendLine("=== Device Info ===")
            appendLine("Model:         ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Android:       ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Build type:    ${Build.TYPE}")
        }

        return CallToolResult(content = listOf(TextContent(text = info.trim())))
    }
}
