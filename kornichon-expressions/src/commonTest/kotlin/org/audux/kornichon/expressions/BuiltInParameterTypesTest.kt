package org.audux.kornichon.expressions

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class BuiltInParameterTypesTest {
    @Test
    fun parsesSingleQuotedStrings() {
        val compiled = ExpressionCompiler.compile("I say {string}")
        assertEquals(listOf("hello"), compiled.match("I say 'hello'"))
    }

    @Test
    fun unescapesBackslashesInStrings() {
        val compiled = ExpressionCompiler.compile("I say {string}")
        assertEquals(listOf("a\\b"), compiled.match("I say \"a\\\\b\""))
    }

    @Test
    fun leavesUnknownEscapesIntact() {
        val compiled = ExpressionCompiler.compile("I say {string}")
        assertEquals(listOf("a\\nb"), compiled.match("I say \"a\\nb\""))
    }

    @Test
    fun parsesNegativeAndLeadingDotFloats() {
        val compiled = ExpressionCompiler.compile("the price is {float}")
        assertEquals(listOf(-3.5), compiled.match("the price is -3.5"))
        assertEquals(listOf(0.5), compiled.match("the price is .5"))
    }

    @Test
    fun exposesAllBuiltInTypes() {
        assertEquals(setOf("string", "int", "float", "word"), BuiltInParameterTypes.all.keys)
    }

    @Test
    fun rejectsBlankParameterTypeNameAndRegexp() {
        assertFailsWith<IllegalArgumentException> { ParameterType(" ", "x") { it } }
        assertFailsWith<IllegalArgumentException> { ParameterType("name", " ") { it } }
    }

    @Test
    fun parameterTypeToStringIncludesNameAndRegexp() {
        val type = ParameterType("hex", "[0-9a-f]+") { it }
        assertTrue(type.toString().contains("hex"))
        assertTrue(type.toString().contains("[0-9a-f]+"))
    }
}
