package dev.wesleydonk.mcp.tools

import io.modelcontextprotocol.kotlin.sdk.types.CallToolRequest
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

fun CallToolRequest.stringOrNull(key: String): String? = arguments?.get(key)?.jsonPrimitive?.contentOrNull

fun CallToolRequest.intOrNull(key: String): Int? = arguments?.get(key)?.jsonPrimitive?.intOrNull

fun CallToolRequest.booleanOrNull(key: String): Boolean? = arguments?.get(key)?.jsonPrimitive?.booleanOrNull

fun CallToolRequest.numberOrNull(key: String): Double? = arguments?.get(key)?.jsonPrimitive?.doubleOrNull
