package org.audux.kornichon.expressions

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.audux.kornichon.expressions.gherkin.Step
import org.audux.kornichon.expressions.gherkin.StepKeyword

class SnippetAndSanitiserTest {
    @Test
    fun generatesSnippetForUndefinedSteps() {
        val snippet =
            SnippetGenerator.generate(
                listOf(
                    Step(StepKeyword.GIVEN, "I have 3 items", 1),
                    Step(StepKeyword.WHEN, "I add 2", 2),
                ),
            )
        assertTrue(snippet.contains("Given(\"I have {int} items\")"))
        assertTrue(snippet.contains("When(\"I add {int}\")"))
    }

    @Test
    fun generatesEmptySnippetForNoSteps() {
        assertEquals("", SnippetGenerator.generate(emptyList()))
    }

    @Test
    fun generatesStringParameterForQuotedTextWithSpaces() {
        val snippet =
            SnippetGenerator.generate(
                listOf(Step(StepKeyword.GIVEN, "I say \"hello world\"", 1)),
            )
        assertTrue(snippet.contains("Given(\"I say {string}\") { arg0: String -> }"))
    }

    @Test
    fun escapesKotlinStringLiteralAndExpressionMetacharacters() {
        val snippet =
            SnippetGenerator.generate(
                listOf(Step(StepKeyword.GIVEN, "I have $5 and {int} (maybe)", 1)),
            )
        assertTrue(
            snippet.contains("Given(\"I have \\$5 and \\\\{int\\\\} \\\\(maybe\\\\)\") { }"),
        )
    }

    @Test
    fun doesNotSplitNumbersInsideWords() {
        val snippet =
            SnippetGenerator.generate(
                listOf(Step(StepKeyword.GIVEN, "I have 3items and 4 items", 1)),
            )
        assertTrue(snippet.contains("Given(\"I have 3items and {int} items\") { arg0: Int -> }"))
    }

    @Test
    fun escapesUnmatchedQuote() {
        val snippet =
            SnippetGenerator.generate(
                listOf(Step(StepKeyword.GIVEN, "I say \"unclosed", 1)),
            )
        assertTrue(snippet.contains("Given(\"I say \\\"unclosed\") { }"))
    }

    @Test
    fun sanitisesScenarioNames() {
        assertEquals("Add one item", TestNameSanitiser.sanitise("Add one item"))
        assertEquals("Add 1 item", TestNameSanitiser.sanitise("Add 1 item!"))
        assertEquals("a b c", TestNameSanitiser.sanitise("a/b\\c"))
        assertEquals("unnamed scenario", TestNameSanitiser.sanitise("   "))
    }

    @Test
    fun generatesStarKeywordSnippet() {
        val snippet =
            SnippetGenerator.generate(
                listOf(Step(StepKeyword.STAR, "I have 1 item", 1)),
            )
        assertTrue(snippet.contains("*(\"I have {int} item\") { arg0: Int -> }"))
    }

    @Test
    fun generatesFloatParameterForDecimals() {
        val snippet =
            SnippetGenerator.generate(
                listOf(Step(StepKeyword.GIVEN, "the price is 3.5", 1)),
            )
        assertTrue(snippet.contains("Given(\"the price is {float}\") { arg0: Double -> }"))
    }

    @Test
    fun generatesIntParameterForNegativeNumbers() {
        val snippet =
            SnippetGenerator.generate(
                listOf(Step(StepKeyword.GIVEN, "I have -3 items", 1)),
            )
        assertTrue(snippet.contains("Given(\"I have {int} items\") { arg0: Int -> }"))
    }

    @Test
    fun handlesEscapedQuotesInsideStrings() {
        val snippet =
            SnippetGenerator.generate(
                listOf(Step(StepKeyword.GIVEN, "I say \"a \\\"b\\\" c\"", 1)),
            )
        assertTrue(snippet.contains("Given(\"I say {string}\") { arg0: String -> }"))
    }

    @Test
    fun escapesControlCharactersInKotlinStringLiteral() {
        val snippet =
            SnippetGenerator.generate(
                listOf(Step(StepKeyword.GIVEN, "line1\nline2\tend", 1)),
            )
        assertTrue(snippet.contains("line1\\nline2\\tend"))
    }
}
