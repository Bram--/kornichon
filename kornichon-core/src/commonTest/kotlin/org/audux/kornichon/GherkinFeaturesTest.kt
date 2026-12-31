package org.audux.kornichon

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import org.audux.kornichon.expressions.gherkin.DataTable
import org.audux.kornichon.expressions.gherkin.DocString
import org.audux.kornichon.expressions.gherkin.GherkinParser
import org.audux.kornichon.expressions.gherkin.ScenarioOutline
import org.audux.kornichon.expressions.gherkin.Step
import org.audux.kornichon.expressions.gherkin.StepKeyword

class GherkinFeaturesTest {
    private class World(val executed: MutableList<String> = mutableListOf())

    private class ArgumentWorld(
        val docStrings: MutableList<String>,
        val tables: MutableList<List<List<String>>>,
    )

    @Test
    fun runsRulesInDeclarationOrderWithFeatureAndRuleBackgrounds() {
        val executed = mutableListOf<String>()
        val registry =
            steps<World> {
                Given("I start with {int} items") { count: Int -> executed += "start $count" }
                When("I add {int}") { amount: Int -> executed += "add $amount" }
                Then("I have {int} items") { expected: Int -> executed += "expect $expected" }
            }
        val feature =
            GherkinParser.parse(
                """
                Feature: Rules
                  Background:
                    Given I start with 0 items

                  Scenario: Top one
                    When I add 1
                    Then I have 1 items

                  Scenario: Top two
                    When I add 4
                    Then I have 4 items

                  Rule: First rule
                    Background:
                      Given I start with 10 items

                    Scenario: Rule one
                      When I add 2
                      Then I have 12 items

                  Rule: Second rule
                    Scenario: Rule two
                      When I add 3
                      Then I have 3 items
                """
                    .trimIndent(),
            )
        val result = ScenarioRunner(registry) { World(executed) }.run(feature)

        assertEquals(
            listOf("Top one", "Top two", "Rule one", "Rule two"),
            result.scenarios.map { it.name },
        )
        assertEquals(
            listOf(
                "start 0",
                "add 1",
                "expect 1",
                "start 0",
                "add 4",
                "expect 4",
                "start 0",
                "start 10",
                "add 2",
                "expect 12",
                "start 0",
                "add 3",
                "expect 3",
            ),
            executed,
        )
        assertEquals(null, result.scenarios[0].ruleName)
        assertEquals(null, result.scenarios[1].ruleName)
        assertEquals("First rule", result.scenarios[2].ruleName)
        assertEquals("Second rule", result.scenarios[3].ruleName)
        assertEquals(
            listOf(
                "I start with 0 items",
                "I start with 10 items",
                "I add 2",
                "I have 12 items",
            ),
            result.scenarios[2].steps.map { it.text },
        )
    }

    @Test
    fun inheritsFeatureRuleOutlineAndExamplesTags() {
        val registry =
            steps<World> {
                Given("I start with {int} items") { _: Int -> }
                When("I add {int}") { _: Int -> }
                Then("I have {int} items") { _: Int -> }
            }
        val feature =
            GherkinParser.parse(
                """
                @feature
                Feature: Tags
                  Scenario: Top
                    Given I start with 0 items

                  @rule
                  Rule: R
                    @outline
                    Scenario Outline: O
                      When I add <n>
                      Then I have <n> items

                      @examples
                      Examples:
                        | n |
                        | 1 |
                """
                    .trimIndent(),
            )
        val result = ScenarioRunner(registry) { World() }.run(feature, TagFilter.parse("@examples"))

        assertEquals(2, result.scenarios.size)
        assertEquals(ScenarioStatus.SKIPPED, result.scenarios[0].status)
        assertEquals(listOf("feature"), result.scenarios[0].tags)
        assertEquals(ScenarioStatus.PASSED, result.scenarios[1].status)
        assertEquals(listOf("feature", "rule", "outline", "examples"), result.scenarios[1].tags)
    }

    @Test
    fun expandsMultipleExamplesBlocksAndSubstitutesPlaceholdersEverywhere() {
        val docStrings = mutableListOf<String>()
        val tables = mutableListOf<List<List<String>>>()
        val registry =
            steps<ArgumentWorld> {
                When("I add {int}") { _: Int -> }
                Then("I have {int} items") { _: Int -> }
                AndWithContext("I have a doc string") { context ->
                    docStrings += assertNotNull(context.argument as? DocString).content
                }
                AndWithContext("I have a table") { context ->
                    tables += assertNotNull(context.argument as? DataTable).rows
                }
            }
        val feature =
            GherkinParser.parse(
                """
                Feature: Outlines
                  Scenario Outline: Add <amount> to <total>
                    When I add <amount>
                    Then I have <total> items
                    And I have a doc string
                      ~~~
                      amount=<amount>
                      ~~~
                    And I have a table
                      | key | value   |
                      | a   | <amount> |
                      | b   | <total>  |

                    Examples: first
                      | amount | total |
                      | 1      | 2     |

                    Examples: second
                      | amount | total |
                      | 10     | 20    |
                """
                    .trimIndent()
                    .replace("~~~", "\"\"\""),
            )
        val result = ScenarioRunner(registry) { ArgumentWorld(docStrings, tables) }.run(feature)

        assertEquals(
            listOf("Add 1 to 2 [1, 2]", "Add 10 to 20 [10, 20]"),
            result.scenarios.map { it.name },
        )
        assertEquals(listOf("amount=1", "amount=10"), docStrings)
        assertEquals(
            listOf(
                listOf(
                    listOf("key", "value"),
                    listOf("a", "1"),
                    listOf("b", "2"),
                ),
                listOf(
                    listOf("key", "value"),
                    listOf("a", "10"),
                    listOf("b", "20"),
                ),
            ),
            tables,
        )
        val firstSteps = result.scenarios[0].steps
        assertEquals("I add 1", firstSteps[0].text)
        assertEquals("I have 2 items", firstSteps[1].text)
        assertEquals("amount=1", assertNotNull(firstSteps[2].argument as? DocString).content)
        assertEquals(
            listOf(listOf("key", "value"), listOf("a", "1"), listOf("b", "2")),
            assertNotNull(firstSteps[3].argument as? DataTable).rows,
        )
    }

    @Test
    fun substitutesPlaceholdersInASinglePass() {
        assertEquals(
            "<b>",
            substitutePlaceholders("<a>", mapOf("a" to "<b>", "b" to "x")),
        )
        assertEquals(
            "<unknown>",
            substitutePlaceholders("<unknown>", mapOf("a" to "1")),
        )
    }

    @Test
    fun dryRunExpandsOutlinesAndRules() {
        val registry =
            steps<World> {
                Given("I start with {int} items") { _: Int -> }
                When("I add {int}") { _: Int -> }
            }
        val feature =
            GherkinParser.parse(
                """
                Feature: Dry run
                  Rule: R
                    Scenario Outline: O
                      When I add <n>
                      Then I have <n> items
                      Examples:
                        | n |
                        | 1 |
                        | 2 |
                """
                    .trimIndent(),
            )
        val undefined = DryRunReporter(registry).undefinedSteps(feature)
        assertEquals(listOf("I have 1 items", "I have 2 items"), undefined.map { it.text })
    }

    @Test
    fun consoleReporterPrintsRuleHeadersAndStepArguments() {
        val feature =
            GherkinParser.parse(
                "Feature: Reporting\n" +
                    "  Rule: R\n" +
                    "    Scenario: S\n" +
                    "      Given I have a doc string\n" +
                    "        \"\"\"\n" +
                    "        hello\n" +
                    "        \"\"\"\n" +
                    "      And I have a table\n" +
                    "        | a | b |\n" +
                    "        | 1 | 2 |\n",
            )
        val steps =
            listOf(
                StepResult(
                    StepKeyword.GIVEN,
                    "I have a doc string",
                    StepStatus.PASSED,
                    argument = DocString("hello"),
                ),
                StepResult(
                    StepKeyword.AND,
                    "I have a table",
                    StepStatus.PASSED,
                    argument = DataTable(listOf(listOf("a", "b"), listOf("1", "2"))),
                ),
            )
        val result = ScenarioResult.fromSteps("S", steps, ruleName = "R")
        val lines = mutableListOf<String>()
        ConsoleReporter(color = false) { line -> lines += line }.report(feature, listOf(result))

        assertTrue(lines.contains("  Rule: R"))
        assertTrue(lines.contains("      \"\"\""))
        assertTrue(lines.contains("      hello"))
        assertTrue(lines.contains("      | a | b |"))
        assertTrue(lines.contains("      | 1 | 2 |"))
    }

    @Test
    fun substitutePlaceholdersHandlesEmptyValuesAndUnclosedTokens() {
        assertEquals("plain text", substitutePlaceholders("plain text", emptyMap()))
        assertEquals("a < b", substitutePlaceholders("a < b", mapOf("a" to "1")))
        assertEquals("<>", substitutePlaceholders("<>", mapOf("a" to "1")))
    }

    @Test
    fun outlineWithoutExamplesExpandsToNothing() {
        val outline =
            ScenarioOutline(
                name = "Add",
                steps = listOf(Step(StepKeyword.WHEN, "I add <amount>", 1)),
            )
        assertTrue(outline.expand().isEmpty())
    }
}
