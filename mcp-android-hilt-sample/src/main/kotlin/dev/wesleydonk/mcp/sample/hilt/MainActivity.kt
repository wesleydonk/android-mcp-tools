package dev.wesleydonk.mcp.sample.hilt

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dagger.hilt.android.AndroidEntryPoint
import dev.wesleydonk.mcp.server.McpServerConfig
import javax.inject.Inject

private val BgTop = Color(0xFF0A0A1A)
private val BgBottom = Color(0xFF0D1425)
private val Teal = Color(0xFF00D4AA)
private val OnSurface = Color(0xFFE2E8F0)
private val OnSurfaceDim = Color(0xFF94A3B8)
private val CardBg = Color(0xFF141428)
private val CardBorder = Color(0xFF1E2D40)

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var mcpToolStatus: McpToolStatus

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        setContent {
            val activeTools by mcpToolStatus.activeTools.collectAsState()
            McpServerScreen(port = McpServerConfig.DEFAULT_PORT, activeTools = activeTools)
        }
    }
}

private data class ToolInfo(val name: String, val description: String, val accent: Color)

private val builtInTools = listOf(
    ToolInfo("logcat_tail", "Streams last N lines from logcat with optional tag & level filters.", Teal),
    ToolInfo("logcat_clear", "Clears the logcat ring buffer.", Color(0xFF60A5FA)),
)

private val sampleTools = listOf(
    ToolInfo("cat_fact", "Returns a random cat fact.", Color(0xFFFBBF24)),
    ToolInfo("app_info", "Returns package name, version, build type, and device details.", Color(0xFFA78BFA)),
    ToolInfo("package_name", "Returns the app package name after a 5-second delay.", Color(0xFFFF7043)),
)

@Composable
private fun McpServerScreen(
    port: Int,
    activeTools: List<String>,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(activeTools) {
        if (activeTools.isEmpty()) {
            snackbarHostState.currentSnackbarData?.dismiss()
        } else {
            snackbarHostState.showSnackbar(
                message = "Running: ${activeTools.joinToString()}",
                duration = SnackbarDuration.Indefinite,
            )
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = Teal,
                    contentColor = Color(0xFF0A0A1A),
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(BgTop, BgBottom)))
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 24.dp,
                    end = 24.dp,
                    top = 48.dp,
                    bottom = 48.dp + innerPadding.calculateBottomPadding(),
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
                StatusBadge()

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "MCP Server",
                    color = OnSurface,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                )
                Text(
                    text = "Active & Listening",
                    color = Teal,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 2.sp,
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Connect from Claude Code or Claude Desktop",
                    color = OnSurfaceDim,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(24.dp))

                TerminalBox(
                    port = port,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(28.dp))

                ToolSection(label = "BUILT-IN TOOLS", tools = builtInTools)

                Spacer(modifier = Modifier.height(16.dp))

                ToolSection(label = "SAMPLE TOOLS", tools = sampleTools)
        }
    }
}

@Composable
private fun StatusBadge(modifier: Modifier = Modifier) {
    val pulse = rememberInfiniteTransition(label = "pulse")
    val scale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(tween(1000), RepeatMode.Reverse),
        label = "scale",
    )
    val alpha by pulse.animateFloat(
        initialValue = 0.6f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1000), RepeatMode.Reverse),
        label = "alpha",
    )

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .scale(scale)
                .drawBehind { drawCircle(Teal.copy(alpha = alpha)) },
        )
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(Teal),
        )
    }
}

@Composable
private fun TerminalBox(port: Int, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val command = "adb forward tcp:$port tcp:$port"

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CardBg)
            .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TrafficDot(Color(0xFFFF5F57))
            Spacer(modifier = Modifier.width(6.dp))
            TrafficDot(Color(0xFFFFBD2E))
            Spacer(modifier = Modifier.width(6.dp))
            TrafficDot(Color(0xFF28CA42))
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "terminal",
                color = OnSurfaceDim,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
            )
            Spacer(modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .border(1.dp, CardBorder, RoundedCornerShape(6.dp))
                    .clickable {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("adb command", command))
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "copy",
                    color = OnSurfaceDim,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "$ $command",
            color = Teal,
            fontSize = 13.sp,
            fontFamily = FontFamily.Monospace,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "# port $port  ·  http://localhost:$port/mcp",
            color = OnSurfaceDim,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
        )
    }
}

@Composable
private fun TrafficDot(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(color),
    )
}

@Composable
private fun ToolSection(label: String, tools: List<ToolInfo>, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.weight(1f).height(1.dp).background(CardBorder))
            Text(
                text = "  $label  ",
                color = OnSurfaceDim,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
            )
            Box(modifier = Modifier.weight(1f).height(1.dp).background(CardBorder))
        }
        Spacer(modifier = Modifier.height(16.dp))
        tools.forEach { tool ->
            ToolCard(tool = tool, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun ToolCard(tool: ToolInfo, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(CardBg)
            .border(1.dp, CardBorder, RoundedCornerShape(10.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(tool.accent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = tool.name.take(2),
                color = tool.accent,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = tool.name,
                color = tool.accent,
                fontSize = 13.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = tool.description,
                color = OnSurfaceDim,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
        }
    }
}
