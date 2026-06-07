package dev.wesleydonk.mcp.tools

import io.modelcontextprotocol.kotlin.sdk.types.ToolSchema
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class ToolArguments {

    private data class Arg(
        val name: String,
        val type: String,
        val description: String,
        val required: Boolean,
        val enum: List<String>?,
    )

    private val args = mutableListOf<Arg>()

    fun string(name: String, description: String, required: Boolean = true, enum: List<String>? = null) {
        args += Arg(name, "string", description, required, enum)
    }

    fun int(name: String, description: String, required: Boolean = true) {
        args += Arg(name, "integer", description, required, null)
    }

    fun boolean(name: String, description: String, required: Boolean = true) {
        args += Arg(name, "boolean", description, required, null)
    }

    fun number(name: String, description: String, required: Boolean = true) {
        args += Arg(name, "number", description, required, null)
    }

    fun toToolSchema(): ToolSchema {
        val properties = buildJsonObject {
            for (arg in args) {
                put(arg.name, buildJsonObject {
                    put("type", arg.type)
                    put("description", arg.description)
                    if (arg.enum != null) {
                        put("enum", buildJsonArray { arg.enum.forEach { add(JsonPrimitive(it)) } })
                    }
                })
            }
        }
        val required = args.filter { it.required }.map { it.name }
        return ToolSchema(properties = properties, required = required)
    }
}

fun toolArguments(block: ToolArguments.() -> Unit): ToolArguments = ToolArguments().apply(block)
