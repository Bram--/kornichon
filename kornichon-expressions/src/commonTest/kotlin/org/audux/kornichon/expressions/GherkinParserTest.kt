package org.audux.kornichon.expressions

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.audux.kornichon.expressions.gherkin.DataTable
import org.audux.kornichon.expressions.gherkin.DocString
import org.audux.kornichon.expressions.gherkin.GherkinParseException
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
    fun parsesFeatureNameTagsDescriptionAndLine() {
        val parsed = GherkinParser.parse(feature)
        assertEquals("Counting", parsed.name)
        assertEquals(listOf("smoke"), parsed.tags)
        assertEquals("A feature about counting.", parsed.description)
        assertEquals(2, parsed.line)
    }

    @Test
    fun parsesBackground() {
        val parsed = GherkinParser.parse(feature)
        val background = assertNotNull(parsed.background)
        assertEquals(5, background.line)
        assertEquals(1, background.steps.size)
        assertEquals(StepKeyword.GIVEN, background.steps.first().keyword)
        assertEquals("I have {int} items", background.steps.first().text)
        assertEquals(6, background.steps.first().line)
    }

    @Test
    fun parsesScenarioWithoutBackgroundSteps() {
        val parsed = GherkinParser.parse(feature)
        val scenario = parsed.scenarios.single()
        assertEquals("Add one", scenario.name)
        assertEquals(listOf("fast"), scenario.tags)
        assertEquals(9, scenario.line)
        assertEquals(2, scenario.steps.size)
        assertEquals(StepKeyword.WHEN, scenario.steps[0].keyword)
        assertEquals(StepKeyword.THEN, scenario.steps[1].keyword)
    }

    @Test
    fun parsesScenarioOutlineExamples() {
        val parsed = GherkinParser.parse(feature)
        val outline = parsed.outlines.single()
        assertEquals("Add many", outline.name)
        assertEquals(13, outline.line)
        assertEquals(2, outline.steps.size)
        val examples = outline.examples.single()
        assertEquals(17, examples.line)
        assertEquals(listOf("amount", "total"), examples.headers)
        assertEquals(listOf(listOf("1", "2"), listOf("2", "3")), examples.rows)
    }

    @Test
    fun parsesRuleWithBackgroundAndChildren() {
        val source =
            """
            Feature: Rules
              Background:
                Given I have 0 items

              @rule
              Rule: Adding
                A rule description.

                Background:
                  Given I have 1 items

                Scenario: One
                  When I add 1
                  Then I have 2 items

                Scenario Outline: Many
                  When I add <amount>
                  Then I have <total> items

                  Examples:
                    | amount | total |
                    | 1      | 2     |
            """
                .trimIndent()
        val parsed = GherkinParser.parse(source)
        assertTrue(parsed.scenarios.isEmpty())
        assertTrue(parsed.outlines.isEmpty())
        val rule = parsed.rules.single()
        assertEquals("Adding", rule.name)
        assertEquals(listOf("rule"), rule.tags)
        assertEquals("A rule description.", rule.description)
        assertEquals(6, rule.line)
        assertEquals(1, rule.background?.steps?.size)
        assertEquals(2, rule.children.size)
        assertEquals("One", rule.scenarios.single().name)
        assertEquals("Many", rule.outlines.single().name)
    }

    @Test
    fun parsesMultipleExamplesBlocksWithTagsAndNames() {
        val source =
            """
            Feature: Outlines
              Scenario Outline: Add
                When I add <amount>
                Then I have <total> items

                @small
                Examples: small
                  | amount | total |
                  | 1      | 2     |

                @large
                Examples: large
                  | amount | total |
                  | 10     | 20    |
            """
                .trimIndent()
        val outline = GherkinParser.parse(source).outlines.single()
        assertEquals(2, outline.examples.size)
        val small = outline.examples[0]
        assertEquals("small", small.name)
        assertEquals(listOf("small"), small.tags)
        assertEquals(listOf(listOf("1", "2")), small.rows)
        val large = outline.examples[1]
        assertEquals("large", large.name)
        assertEquals(listOf("large"), large.tags)
        assertEquals(listOf(listOf("10", "20")), large.rows)
    }

    @Test
    fun parsesAliases() {
        val source =
            """
            Feature: Aliases
              Example: One
                Given I have 0 items

              Scenario Template: Many
                When I add <amount>
                Then I have <total> items

                Scenarios:
                  | amount | total |
                  | 1      | 2     |
            """
                .trimIndent()
        val parsed = GherkinParser.parse(source)
        assertEquals("One", parsed.scenarios.single().name)
        assertEquals("Many", parsed.outlines.single().name)
        assertEquals(listOf("amount", "total"), parsed.outlines.single().examples.single().headers)
    }

    @Test
    fun parsesAllStepKeywords() {
        val source =
            """
            Feature: Keywords
              Scenario: All
                Given I have 0 items
                When I add 1
                Then I have 1 items
                And I have 1 items
                But I have 1 items
                * I have 1 items
            """
                .trimIndent()
        val steps = GherkinParser.parse(source).scenarios.single().steps
        assertEquals(
            listOf(
                StepKeyword.GIVEN,
                StepKeyword.WHEN,
                StepKeyword.THEN,
                StepKeyword.AND,
                StepKeyword.BUT,
                StepKeyword.STAR,
            ),
            steps.map { it.keyword },
        )
    }

    @Test
    fun parsesDocStringsWithMediaTypeAndIndentation() {
        val source =
            "Feature: Doc strings\n" +
                "  Scenario: Quoted\n" +
                "    Given I have a doc string\n" +
                "      \"\"\"json\n" +
                "      {\"a\": 1}\n" +
                "      \"\"\"\n" +
                "    And I have a backtick doc string\n" +
                "      ```\n" +
                "      line one\n" +
                "      line two\n" +
                "      ```\n"
        val steps = GherkinParser.parse(source).scenarios.single().steps
        val first = assertNotNull(steps[0].argument as? DocString)
        assertEquals("json", first.mediaType)
        assertEquals("{\"a\": 1}", first.content)
        assertEquals(4, first.line)
        val second = assertNotNull(steps[1].argument as? DocString)
        assertNull(second.mediaType)
        assertEquals("line one\nline two", second.content)
        assertEquals(8, second.line)
    }

    @Test
    fun parsesDataTablesWithEscaping() {
        val source =
            """
            Feature: Tables
              Scenario: Table
                Given I have a table
                  | name  | value    |
                  | a\|b  | c\\d     |
                  | line  | one\n two |
            """
                .trimIndent()
        val step = GherkinParser.parse(source).scenarios.single().steps.single()
        val table = assertNotNull(step.argument as? DataTable)
        assertEquals(4, table.line)
        assertEquals(listOf("name", "value"), table.header)
        assertEquals(
            listOf(
                listOf("a|b", "c\\d"),
                listOf("line", "one\n two"),
            ),
            table.body,
        )
    }

    @Test
    fun parsesDescriptionsOnAllContainers() {
        val source =
            """
            Feature: Descriptions
              Feature description line 1.
              Feature description line 2.

              Rule: A rule
                Rule description.

                Background:
                  Background description.

                  Given I have 0 items

                Scenario: A scenario
                  Scenario description.

                  When I add 1
            """
                .trimIndent()
        val parsed = GherkinParser.parse(source)
        assertEquals("Feature description line 1.\nFeature description line 2.", parsed.description)
        val rule = parsed.rules.single()
        assertEquals("Rule description.", rule.description)
        assertEquals("Background description.", rule.background?.description)
        assertEquals("Scenario description.", rule.scenarios.single().description)
    }

    @Test
    fun failsWithoutFeatureLine() {
        assertFailsWith<GherkinParseException> { GherkinParser.parse("Scenario: nope") }
    }

    @Test
    fun failsOnMultipleFeatures() {
        assertFailsWith<GherkinParseException> {
            GherkinParser.parse("Feature: A\nFeature: B")
        }
    }

    @Test
    fun failsOnBackgroundAfterScenario() {
        assertFailsWith<GherkinParseException> {
            GherkinParser.parse(
                """
                Feature: A
                  Scenario: S
                    Given I have 0 items
                  Background:
                    Given I have 1 items
                """
                    .trimIndent(),
            )
        }
    }

    @Test
    fun failsOnDuplicateBackground() {
        assertFailsWith<GherkinParseException> {
            GherkinParser.parse(
                """
                Feature: A
                  Background:
                    Given I have 0 items
                  Background:
                    Given I have 1 items
                """
                    .trimIndent(),
            )
        }
    }

    @Test
    fun failsOnExamplesOutsideOutline() {
        assertFailsWith<GherkinParseException> {
            GherkinParser.parse(
                """
                Feature: A
                  Scenario: S
                    Given I have 0 items
                    Examples:
                      | a |
                      | 1 |
                """
                    .trimIndent(),
            )
        }
    }

    @Test
    fun failsOnUnclosedDocString() {
        assertFailsWith<GherkinParseException> {
            GherkinParser.parse(
                "Feature: A\n  Scenario: S\n    Given I have 0 items\n      \"\"\"\n      content\n",
            )
        }
    }

    @Test
    fun failsOnDocStringWithoutStep() {
        assertFailsWith<GherkinParseException> {
            GherkinParser.parse(
                "Feature: A\n  Scenario: S\n    \"\"\"\n    content\n    \"\"\"\n",
            )
        }
    }

    @Test
    fun failsOnDataTableWithoutStep() {
        assertFailsWith<GherkinParseException> {
            GherkinParser.parse(
                """
                Feature: A
                  Scenario: S
                    | a | b |
                """
                    .trimIndent(),
            )
        }
    }

    @Test
    fun failsOnRaggedExamplesTable() {
        assertFailsWith<GherkinParseException> {
            GherkinParser.parse(
                """
                Feature: A
                  Scenario Outline: O
                    Given I have <n> items
                    Examples:
                      | n | m |
                      | 1 |
                """
                    .trimIndent(),
            )
        }
    }

    @Test
    fun failsOnTagsWithoutNode() {
        assertFailsWith<GherkinParseException> {
            GherkinParser.parse(
                """
                Feature: A
                  @tag
                """
                    .trimIndent(),
            )
        }
    }

    @Test
    fun failsOnTagsOnBackground() {
        assertFailsWith<GherkinParseException> {
            GherkinParser.parse(
                """
                Feature: A
                  @tag
                  Background:
                    Given I have 0 items
                """
                    .trimIndent(),
            )
        }
    }

    @Test
    fun failsOnUnexpectedLine() {
        assertFailsWith<GherkinParseException> {
            GherkinParser.parse(
                """
                Feature: A
                  Scenario: S
                    Given I have 0 items
                    not a step
                """
                    .trimIndent(),
            )
        }
    }

    @Test
    fun failsOnStepOutsideScenario() {
        assertFailsWith<GherkinParseException> {
            GherkinParser.parse(
                """
                Feature: A
                  Given I have 0 items
                """
                    .trimIndent(),
            )
        }
    }

    @Test
    fun failsOnEmptyTableRow() {
        assertFailsWith<GherkinParseException> {
            GherkinParser.parse(
                """
                Feature: A
                  Scenario: S
                    Given I have 0 items
                    |
                """
                    .trimIndent(),
            )
        }
    }

    @Test
    fun ignoresComments() {
        val source =
            """
            # leading comment
            Feature: Comments
              # inside feature
              Scenario: One
                # before step
                Given I have 0 items
            """
                .trimIndent()
        val parsed = GherkinParser.parse(source)
        assertEquals("Comments", parsed.name)
        assertEquals(1, parsed.scenarios.single().steps.size)
    }

    @Test
    fun parsesMultipleTagsOnOneLine() {
        val source =
            """
            @smoke @fast
            Feature: Tags
              Scenario: One
                Given I have 0 items
            """
                .trimIndent()
        assertEquals(listOf("smoke", "fast"), GherkinParser.parse(source).tags)
    }

    @Test
    fun failsOnInvalidTagLine() {
        assertFailsWith<GherkinParseException> {
            GherkinParser.parse(
                """
                Feature: A
                  @
                  Scenario: S
                    Given I have 0 items
                """
                    .trimIndent(),
            )
        }
    }

    @Test
    fun failsOnDuplicateRuleBackground() {
        assertFailsWith<GherkinParseException> {
            GherkinParser.parse(
                """
                Feature: A
                  Rule: R
                    Background:
                      Given I have 0 items
                    Background:
                      Given I have 1 items
                """
                    .trimIndent(),
            )
        }
    }

    @Test
    fun failsOnRuleBackgroundAfterScenario() {
        assertFailsWith<GherkinParseException> {
            GherkinParser.parse(
                """
                Feature: A
                  Rule: R
                    Scenario: S
                      Given I have 0 items
                    Background:
                      Given I have 1 items
                """
                    .trimIndent(),
            )
        }
    }

    @Test
    fun failsOnExamplesWithoutTable() {
        assertFailsWith<GherkinParseException> {
            GherkinParser.parse(
                """
                Feature: A
                  Scenario Outline: O
                    Given I have <n> items
                    Examples:
                """
                    .trimIndent(),
            )
        }
    }

    @Test
    fun failsOnSecondArgumentOnAStep() {
        assertFailsWith<GherkinParseException> {
            GherkinParser.parse(
                "Feature: A\n" +
                    "  Scenario: S\n" +
                    "    Given I have a doc string\n" +
                    "      \"\"\"\n" +
                    "      one\n" +
                    "      \"\"\"\n" +
                    "      \"\"\"\n" +
                    "      two\n" +
                    "      \"\"\"\n",
            )
        }
    }

    @Test
    fun failsOnDataTableAfterDocString() {
        assertFailsWith<GherkinParseException> {
            GherkinParser.parse(
                "Feature: A\n" +
                    "  Scenario: S\n" +
                    "    Given I have a doc string\n" +
                    "      \"\"\"\n" +
                    "      one\n" +
                    "      \"\"\"\n" +
                    "      | a | b |\n",
            )
        }
    }

    @Test
    fun failsOnDocStringWithoutStepContainer() {
        assertFailsWith<GherkinParseException> {
            GherkinParser.parse(
                "Feature: A\n" +
                    "  Scenario Outline: O\n" +
                    "    Given I have <n> items\n" +
                    "    Examples:\n" +
                    "      | n |\n" +
                    "      | 1 |\n" +
                    "      \"\"\"\n" +
                    "      content\n" +
                    "      \"\"\"\n",
            )
        }
    }

    @Test
    fun failsOnDataTableWithoutStepContainer() {
        assertFailsWith<GherkinParseException> {
            GherkinParser.parse(
                """
                Feature: A
                  | a | b |
                """
                    .trimIndent(),
            )
        }
    }

    @Test
    fun parsesExamplesAndOutlineDescriptions() {
        val source =
            """
            Feature: Descriptions
              Scenario Outline: O
                Outline description.
                Given I have <n> items
                Examples:
                  Examples description.
                  | n |
                  | 1 |
            """
                .trimIndent()
        val outline = GherkinParser.parse(source).outlines.single()
        assertEquals("Outline description.", outline.description)
        assertEquals("Examples description.", outline.examples.single().description)
    }

    @Test
    fun parsesTableRowWithoutTrailingPipe() {
        val source =
            """
            Feature: Tables
              Scenario: Table
                Given I have a table
                  | a | b
            """
                .trimIndent()
        val table =
            assertNotNull(
                GherkinParser.parse(source).scenarios.single().steps.single().argument
                    as? DataTable,
            )
        assertEquals(listOf("a", "b"), table.rows.single())
    }

    @Test
    fun keepsUnknownTableEscapes() {
        val source =
            """
            Feature: Tables
              Scenario: Table
                Given I have a table
                  | a\q |
            """
                .trimIndent()
        val table =
            assertNotNull(
                GherkinParser.parse(source).scenarios.single().steps.single().argument
                    as? DataTable,
            )
        assertEquals(listOf("a\\q"), table.rows.single())
    }

    @Test
    fun parsesStarStepWithNoText() {
        val source =
            """
            Feature: Star
              Scenario: S
                *
            """
                .trimIndent()
        val step = GherkinParser.parse(source).scenarios.single().steps.single()
        assertEquals(StepKeyword.STAR, step.keyword)
        assertEquals("", step.text)
    }

    @Test
    fun emptyDataTableHasEmptyHeaderAndBody() {
        val table = DataTable(emptyList())
        assertTrue(table.header.isEmpty())
        assertTrue(table.body.isEmpty())
    }
}
