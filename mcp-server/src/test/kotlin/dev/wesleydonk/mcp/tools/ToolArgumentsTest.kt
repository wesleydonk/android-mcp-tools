package dev.wesleydonk.mcp.tools

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ToolArgumentsTest {

    @Test
    fun `empty arguments produces empty schema`() {
        val schema = toolArguments {}.toToolSchema()
        assertTrue(schema.properties?.isEmpty() ?: true)
        assertTrue(schema.required?.isEmpty() ?: true)
    }

    @Test
    fun `required string argument appears in properties and required list`() {
        val schema = toolArguments {
            string("query", description = "Search query")
        }.toToolSchema()

        val prop = schema.properties?.get("query") as JsonObject
        assertEquals(JsonPrimitive("string"), prop["type"])
        assertEquals(JsonPrimitive("Search query"), prop["description"])
        assertEquals(listOf("query"), schema.required.orEmpty())
    }

    @Test
    fun `optional argument is absent from required list`() {
        val schema = toolArguments {
            string("tag", description = "Optional tag", required = false)
        }.toToolSchema()

        assertTrue("tag" in (schema.properties?.keys ?: emptySet()))
        assertTrue(schema.required?.isEmpty() ?: true)
    }

    @Test
    fun `int argument uses integer type`() {
        val schema = toolArguments {
            int("lines", description = "Line count")
        }.toToolSchema()

        val prop = schema.properties?.get("lines") as JsonObject
        assertEquals(JsonPrimitive("integer"), prop["type"])
    }

    @Test
    fun `boolean argument uses boolean type`() {
        val schema = toolArguments {
            boolean("verbose", description = "Enable verbose output")
        }.toToolSchema()

        val prop = schema.properties?.get("verbose") as JsonObject
        assertEquals(JsonPrimitive("boolean"), prop["type"])
    }

    @Test
    fun `number argument uses number type`() {
        val schema = toolArguments {
            number("threshold", description = "Threshold value")
        }.toToolSchema()

        val prop = schema.properties?.get("threshold") as JsonObject
        assertEquals(JsonPrimitive("number"), prop["type"])
    }

    @Test
    fun `string argument with enum includes enum array`() {
        val schema = toolArguments {
            string("level", description = "Log level", enum = listOf("V", "D", "I", "W", "E"))
        }.toToolSchema()

        val prop = schema.properties?.get("level") as JsonObject
        val enum = prop["enum"] as JsonArray
        assertEquals(listOf("V", "D", "I", "W", "E"), enum.map { (it as JsonPrimitive).content })
    }

    @Test
    fun `string argument without enum has no enum field`() {
        val schema = toolArguments {
            string("name", description = "A name")
        }.toToolSchema()

        val prop = schema.properties?.get("name") as JsonObject
        assertNull(prop["enum"])
    }

    @Test
    fun `only required arguments appear in required list`() {
        val schema = toolArguments {
            string("required_arg", description = "Required", required = true)
            string("optional_arg", description = "Optional", required = false)
            int("also_required", description = "Also required", required = true)
        }.toToolSchema()

        assertEquals(setOf("required_arg", "also_required"), schema.required.orEmpty().toSet())
    }

    @Test
    fun `multiple arguments all appear in properties`() {
        val schema = toolArguments {
            string("a", description = "A")
            int("b", description = "B")
            boolean("c", description = "C")
        }.toToolSchema()

        assertEquals(setOf("a", "b", "c"), schema.properties?.keys)
    }
}
