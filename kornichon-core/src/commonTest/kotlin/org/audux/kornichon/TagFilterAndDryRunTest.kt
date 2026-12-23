package org.audux.kornichon

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.audux.kornichon.expressions.gherkin.GherkinParser

class TagFilterAndDryRunTest {
    private class World

    @Test
    fun parsesSimpleTag() {
        val filter = TagFilter.parse("@smoke")
        assertTrue(filter.matches(setOf("smoke")))
        assertFalse(filter.matches(setOf("slow")))
    }

    @Test
    fun parsesAndOrNot() {
        val filter = TagFilter.parse("@smoke and not @slow")
        assertTrue(filter.matches(setOf("smoke")))
        assertFalse(filter.matches(setOf("smoke", "slow")))

        val orFilter = TagFilter.parse("@a or @b")
        assertTrue(orFilter.matches(setOf("b")))
        assertFalse(orFilter.matches(setOf("c")))
    }

    @Test
    fun parsesParentheses() {
        val filter = TagFilter.parse("(@a or @b) and @c")
        assertTrue(filter.matches(setOf("a", "c")))
        assertFalse(filter.matches(setOf("a")))
    }

    @Test
    fun reportsUndefinedStepsAndSnippet() {
        val registry =
            steps<World> {
                Given("I have {int} items") { _: Int -> }
            }
        val feature =
            GherkinParser.parse(
                """
                Feature: Counting
                  Scenario: Add
                    Given I have 1 items
                    When I add 2
                """
                    .trimIndent(),
            )
        // The feature uses concrete values; the registry uses expressions.
        val reporter = DryRunReporter(registry)
        val undefined = reporter.undefinedSteps(feature)
        assertEquals(1, undefined.size)
        assertEquals("I add 2", undefined.single().text)
        assertTrue(reporter.snippet(feature).contains("When(\"I add {int}\")"))
    }
}
