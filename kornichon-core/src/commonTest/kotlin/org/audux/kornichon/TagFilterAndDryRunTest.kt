package org.audux.kornichon

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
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

    @Test
    fun rejectsMalformedTagFilters() {
        assertFailsWith<TagFilterException> { TagFilter.parse("") }
        assertFailsWith<TagFilterException> { TagFilter.parse("(@a") }
        assertFailsWith<TagFilterException> { TagFilter.parse("@a @b") }
    }

    @Test
    fun andBindsTighterThanOr() {
        val filter = TagFilter.parse("@a or @b and @c")
        assertTrue(filter.matches(setOf("a")))
        assertFalse(filter.matches(setOf("b")))
        assertTrue(filter.matches(setOf("b", "c")))
    }

    @Test
    fun supportsNestedNot() {
        val filter = TagFilter.parse("not not @a")
        assertTrue(filter.matches(setOf("a")))
        assertFalse(filter.matches(setOf("b")))
    }

    @Test
    fun acceptsTagsWithoutAtPrefix() {
        val filter = TagFilter.parse("smoke")
        assertTrue(filter.matches(setOf("smoke")))
    }

    @Test
    fun snippetIsEmptyWhenEveryStepIsDefined() {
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
                """
                    .trimIndent(),
            )
        assertEquals("", DryRunReporter(registry).snippet(feature))
    }

    @Test
    fun dryRunIncludesFeatureBackgroundAndRuleScenarios() {
        val registry =
            steps<World> {
                Given("I start with {int} items") { _: Int -> }
            }
        val feature =
            GherkinParser.parse(
                """
                Feature: Dry run
                  Background:
                    Given I start with 0 items
                  Rule: R
                    Scenario: S
                      When I add 1
                """
                    .trimIndent(),
            )
        val undefined = DryRunReporter(registry).undefinedSteps(feature)
        assertEquals(listOf("I add 1"), undefined.map { it.text })
    }
}
