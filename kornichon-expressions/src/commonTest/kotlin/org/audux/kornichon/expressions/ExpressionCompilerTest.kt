package org.audux.kornichon.expressions

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ExpressionCompilerTest {
    @Test
    fun compilesStringParameter() {
        val compiled = ExpressionCompiler.compile("I have a {string} in my hand")
        assertEquals(listOf("a cucumber"), compiled.match("I have a \"a cucumber\" in my hand"))
        assertNull(compiled.match("I have a cucumber in my hand"))
    }

    @Test
    fun compilesIntParameter() {
        val compiled = ExpressionCompiler.compile("I have {int} items")
        assertEquals(listOf(42), compiled.match("I have 42 items"))
        assertEquals(listOf(-7), compiled.match("I have -7 items"))
        assertNull(compiled.match("I have many items"))
    }

    @Test
    fun compilesFloatParameter() {
        val compiled = ExpressionCompiler.compile("the price is {float}")
        assertEquals(listOf(3.5), compiled.match("the price is 3.5"))
        assertEquals(listOf(10.0), compiled.match("the price is 10"))
    }

    @Test
    fun compilesWordParameter() {
        val compiled = ExpressionCompiler.compile("I say {word}")
        assertEquals(listOf("hello"), compiled.match("I say hello"))
        assertNull(compiled.match("I say hello world"))
    }

    @Test
    fun compilesMultipleParametersInOrder() {
        val compiled = ExpressionCompiler.compile("I add {int} and {int}")
        assertEquals(listOf(1, 2), compiled.match("I add 1 and 2"))
    }

    @Test
    fun compilesStringFollowedByAnotherParameter() {
        val compiled = ExpressionCompiler.compile("I have {string} and {int} items")
        assertEquals(listOf("a cucumber", 3), compiled.match("I have \"a cucumber\" and 3 items"))
    }

    @Test
    fun compilesMultipleStringParameters() {
        val compiled = ExpressionCompiler.compile("I sign in as {string} with password {string}")
        assertEquals(
            listOf("alice@example.com", "wonderland"),
            compiled.match("I sign in as \"alice@example.com\" with password \"wonderland\""),
        )
    }

    @Test
    fun unescapesQuotesInStringParameter() {
        val compiled = ExpressionCompiler.compile("I say {string}")
        assertEquals(listOf("a \"quoted\" word"), compiled.match("I say \"a \\\"quoted\\\" word\""))
    }

    @Test
    fun compilesParameterTypeWithCapturingGroupFollowedByAnotherParameter() {
        val color = ParameterType("color", "(red|green|blue)") { it }
        val compiled =
            ExpressionCompiler.compile("I pick {color} and {int}", mapOf("color" to color))
        assertEquals(listOf("green", 2), compiled.match("I pick green and 2"))
    }

    @Test
    fun supportsInlineRegexpParameter() {
        val compiled = ExpressionCompiler.compile("I pick {color:red|green|blue}")
        assertEquals(listOf("green"), compiled.match("I pick green"))
        assertNull(compiled.match("I pick yellow"))
    }

    @Test
    fun supportsOptionalGroups() {
        val compiled = ExpressionCompiler.compile("I have {int} cucumber(s)")
        assertEquals(listOf(1), compiled.match("I have 1 cucumber"))
        assertEquals(listOf(2), compiled.match("I have 2 cucumbers"))
    }

    @Test
    fun supportsAlternativeGroups() {
        val compiled = ExpressionCompiler.compile("I eat (a/an) apple")
        assertEquals(emptyList(), compiled.match("I eat a apple"))
        assertEquals(emptyList(), compiled.match("I eat an apple"))
    }

    @Test
    fun resolvesCustomParameterTypes() {
        val custom = ParameterType("hex", "[0-9a-f]+") { it.toInt(16) }
        val compiled = ExpressionCompiler.compile("the value is {hex}", mapOf("hex" to custom))
        assertEquals(listOf(255), compiled.match("the value is ff"))
    }

    @Test
    fun failsOnUnknownParameterType() {
        assertFailsWith<ExpressionException> {
            ExpressionCompiler.compile("I use {unknown}")
        }
    }

    @Test
    fun failsOnUnclosedParameter() {
        assertFailsWith<ExpressionException> {
            ExpressionCompiler.compile("I use {int")
        }
    }

    @Test
    fun failsOnUnclosedGroup() {
        assertFailsWith<ExpressionException> {
            ExpressionCompiler.compile("I have (unclosed")
        }
    }

    @Test
    fun failsOnMalformedParameter() {
        assertFailsWith<ExpressionException> {
            ExpressionCompiler.compile("I have {}")
        }
    }

    @Test
    fun supportsEscapedCharacters() {
        val compiled = ExpressionCompiler.compile("I have \\{int\\} and a\\/b")
        assertEquals(emptyList(), compiled.match("I have {int} and a/b"))
    }

    @Test
    fun supportsEscapedSlashInsideAlternativeGroup() {
        val compiled = ExpressionCompiler.compile("I eat (a\\/b/c)")
        assertEquals(emptyList(), compiled.match("I eat a/b"))
        assertEquals(emptyList(), compiled.match("I eat c"))
    }

    @Test
    fun supportsNestedGroups() {
        val compiled = ExpressionCompiler.compile("I have (a(b))")
        assertEquals(emptyList(), compiled.match("I have a(b)"))
        assertEquals(emptyList(), compiled.match("I have a(b"))
    }

    @Test
    fun ignoresNonCapturingGroupsWhenIndexingParameters() {
        val color = ParameterType("color", "(?:red|green|blue)") { it }
        val compiled =
            ExpressionCompiler.compile("I pick {color} and {int}", mapOf("color" to color))
        assertEquals(listOf("green", 2), compiled.match("I pick green and 2"))
    }

    @Test
    fun ignoresLookaroundsWhenIndexingParameters() {
        val lookahead = ParameterType("lookahead", "(?=a)a") { it }
        val compiled =
            ExpressionCompiler.compile(
                "I pick {lookahead} and {int}",
                mapOf("lookahead" to lookahead),
            )
        assertEquals(listOf("a", 2), compiled.match("I pick a and 2"))

        val negative = ParameterType("negative", "(?!x)a") { it }
        val negativeCompiled =
            ExpressionCompiler.compile("I pick {negative} and {int}", mapOf("negative" to negative))
        assertEquals(listOf("a", 2), negativeCompiled.match("I pick a and 2"))
    }

    @Test
    fun countsNamedGroupsAsCapturing() {
        val color = ParameterType("color", "(?<name>red|green)") { it }
        val compiled =
            ExpressionCompiler.compile("I pick {color} and {int}", mapOf("color" to color))
        assertEquals(listOf("green", 2), compiled.match("I pick green and 2"))
    }

    @Test
    fun ignoresParenthesesInCharacterClassesAndEscapes() {
        val parens = ParameterType("parens", "[()]+") { it }
        val compiled =
            ExpressionCompiler.compile("I have {parens} and {int}", mapOf("parens" to parens))
        assertEquals(listOf("()", 2), compiled.match("I have () and 2"))

        val escaped = ParameterType("escaped", "\\(x\\)") { it }
        val escapedCompiled =
            ExpressionCompiler.compile("I have {escaped} and {int}", mapOf("escaped" to escaped))
        assertEquals(listOf("(x)", 2), escapedCompiled.match("I have (x) and 2"))
    }

    @Test
    fun advancesPastMultipleCapturingGroupsInAParameterType() {
        val pair = ParameterType("pair", "(a)(b)") { it }
        val compiled = ExpressionCompiler.compile("I have {pair} and {int}", mapOf("pair" to pair))
        assertEquals(listOf("ab", 2), compiled.match("I have ab and 2"))
    }

    @Test
    fun compiledExpressionToStringIncludesSourceAndRegexp() {
        val compiled = ExpressionCompiler.compile("I have {int} items")
        val text = compiled.toString()
        assertTrue(text.contains("I have {int} items"))
        assertTrue(text.contains(compiled.regexp))
    }
}
