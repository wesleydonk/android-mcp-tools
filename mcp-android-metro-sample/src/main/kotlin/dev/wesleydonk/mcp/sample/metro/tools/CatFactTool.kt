package dev.wesleydonk.mcp.sample.metro.tools

import android.content.Context
import dev.wesleydonk.mcp.android.AndroidMcpTool
import dev.wesleydonk.mcp.sample.metro.AppScope
import dev.wesleydonk.mcp.tools.ToolArguments
import dev.wesleydonk.mcp.tools.intOrNull
import dev.wesleydonk.mcp.tools.toolArguments
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.serialization.kotlinx.json.json
import io.modelcontextprotocol.kotlin.sdk.types.CallToolRequest
import io.modelcontextprotocol.kotlin.sdk.types.CallToolResult
import io.modelcontextprotocol.kotlin.sdk.types.TextContent
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class CatFactResponse(
    val fact: String,
    val length: Int,
)

@ContributesIntoSet(AppScope::class)
@Inject
class CatFactTool : AndroidMcpTool {

    override val name = "cat_fact"
    override val description = "Returns a random cat fact."

    override val arguments: ToolArguments = toolArguments {
        int("max_length", description = "Maximum character length of the returned fact", required = false)
    }

    private val client = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    override suspend fun handle(context: Context, request: CallToolRequest): CallToolResult {
        val maxLength = request.intOrNull("max_length") ?: 140
        val response: CatFactResponse = client
            .get("https://catfact.ninja/fact?max_length=$maxLength")
            .body()
        return CallToolResult(content = listOf(TextContent(text = response.fact)))
    }
}
