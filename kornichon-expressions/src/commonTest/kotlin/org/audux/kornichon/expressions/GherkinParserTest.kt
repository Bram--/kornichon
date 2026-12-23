package org.audux.kornichon.expressions

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.audux.kornichon.expressions.gherkin.GherkinParser
import org.audux.kornichon.expressions.gherkin.StepKeyword

class GherkinParserTest {
    private val feature =
        """
        @smoke
        Feature: Counting
          A feature about counting.

          Background:
            Given I have {int} items

          @fast
          Scenario: Add one
            When I add {int}
            Then I have {int} items

          Scenario Outline: Add many
            When I add <amount>
            Then I have <total> items

            Examples:
              | amount | total |
              | 1      | 2     |
              | 2      | 3     |
        """
            .trimIndent()

    @Test
    fun parsesFeatureNameAndTags() {
        val parsed = GherkinParser.parse(feature)
        assertEquals("Counting", parsed.name)
        assertEquals(listOf("smoke"), parsed.tags)
    }

    @Test
    fun parsesBackground() {
        val parsed = GherkinParser.parse(feature)
        assertEquals(1, parsed.background.size)
        assertEquals(StepKeyword.GIVEN, parsed.background.first().keyword)
        assertEquals("I have {int} items", parsed.background.first().text)
    }

    @Test
    fun parsesScenarioWithBackgroundSteps() {
        val parsed = GherkinParser.parse(feature)
        val scenario = parsed.scenarios.single()
        assertEquals("Add one", scenario.name)
        assertEquals(listOf("fast"), scenario.tags)
        // Background step is prepended.
        assertEquals(3, scenario.steps.size)
        assertEquals(StepKeyword.WHEN, scenario.steps[1].keyword)
        assertEquals(StepKeyword.THEN, scenario.steps[2].keyword)
    }

    @Test
    fun parsesScenarioOutlineExamples() {
        val parsed = GherkinParser.parse(feature)
        val outline = parsed.outlines.single()
        assertEquals("Add many", outline.name)
        assertEquals(listOf("amount", "total"), outline.exampleHeaders)
        assertEquals(2, outline.examples.size)
        assertEquals(listOf("1", "2"), outline.examples.first())
    }

    @Test
    fun failsWithoutFeatureLine() {
        assertFailsWith<org.audux.kornichon.expressions.gherkin.GherkinParseException> {
            GherkinParser.parse("Scenario: nope")
        }
    }
}
