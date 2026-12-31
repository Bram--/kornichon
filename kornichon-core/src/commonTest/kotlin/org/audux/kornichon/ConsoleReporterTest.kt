package org.audux.kornichon

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.audux.kornichon.expressions.gherkin.DataTable
import org.audux.kornichon.expressions.gherkin.DocString
import org.audux.kornichon.expressions.gherkin.GherkinParser
import org.audux.kornichon.expressions.gherkin.Rule
import org.audux.kornichon.expressions.gherkin.StepKeyword

class ConsoleReporterTest {
    private val feature =
        GherkinParser.parse(
            """
            @smoke
            Feature: Counting
              A small feature.

              @fast
              Scenario: Add one
                Given I have 0 items
                When I add 1
                Then I have 1 items
            """
                .trimIndent(),
        )

    private fun render(
        feature: org.audux.kornichon.expressions.gherkin.Feature,
        results: List<ScenarioResult>,
        color: Boolean = false,
    ): List<String> {
        val lines = mutableListOf<String>()
        ConsoleReporter(color = color) { line -> lines += line }.report(feature, results)
        return lines
    }

    @Test
    fun rendersPassedFeatureWithTagsAndDescription() {
        val steps =
            listOf(
                StepResult(StepKeyword.GIVEN, "I have 0 items", StepStatus.PASSED),
                StepResult(StepKeyword.WHEN, "I add 1", StepStatus.PASSED),
                StepResult(StepKeyword.THEN, "I have 1 items", StepStatus.PASSED),
            )
        val result = ScenarioResult.fromSteps("Add one", steps, listOf("fast"))

        assertEquals(
            listOf(
                "@smoke",
                "Feature: Counting",
                "  A small feature.",
                "",
                "  @fast",
                "  Scenario: Add one",
                "    ✔ Given I have 0 items",
                "    ✔ When I add 1",
                "    ✔ Then I have 1 items",
                "",
                "1 scenario (1 passed)",
            ),
            render(feature, listOf(result)),
        )
    }

    @Test
    fun rendersFailureWithErrorAndSkippedSteps() {
        val error = IllegalStateException("boom")
        val steps =
            listOf(
                StepResult(StepKeyword.GIVEN, "I have 0 items", StepStatus.PASSED),
                StepResult(StepKeyword.WHEN, "I add 1", StepStatus.FAILED, error),
                StepResult(StepKeyword.THEN, "I have 1 items", StepStatus.SKIPPED),
            )
        val result = ScenarioResult.fromSteps("Add one", steps)

        assertEquals(
            listOf(
                "@smoke",
                "Feature: Counting",
                "  A small feature.",
                "",
                "  Scenario: Add one",
                "    ✔ Given I have 0 items",
                "    ✘ When I add 1",
                "      boom",
                "    - Then I have 1 items",
                "",
                "1 scenario (1 failed)",
            ),
            render(feature, listOf(result)),
        )
    }

    @Test
    fun rendersUndefinedAndSkippedScenarios() {
        val undefined =
            ScenarioResult.fromSteps(
                "Missing",
                listOf(
                    StepResult(StepKeyword.GIVEN, "I have 0 items", StepStatus.PASSED),
                    StepResult(StepKeyword.WHEN, "I add 1", StepStatus.UNDEFINED),
                ),
            )
        val skipped =
            ScenarioResult.fromSteps(
                "Skipped",
                listOf(StepResult(StepKeyword.GIVEN, "I have 0 items", StepStatus.SKIPPED)),
            )

        assertEquals(
            listOf(
                "@smoke",
                "Feature: Counting",
                "  A small feature.",
                "",
                "  Scenario: Missing",
                "    ✔ Given I have 0 items",
                "    ? When I add 1",
                "",
                "  Scenario: Skipped",
                "    - Given I have 0 items",
                "",
                "2 scenarios (1 undefined, 1 skipped)",
            ),
            render(feature, listOf(undefined, skipped)),
        )
    }

    @Test
    fun rendersEmptyFeature() {
        val empty = GherkinParser.parse("Feature: Empty")
        assertEquals(
            listOf("Feature: Empty", "", "0 scenarios"),
            render(empty, emptyList()),
        )
    }

    @Test
    fun usesAnsiColorsWhenEnabled() {
        val passed =
            ScenarioResult.fromSteps(
                "Add one",
                listOf(StepResult(StepKeyword.GIVEN, "I have 0 items", StepStatus.PASSED)),
            )
        val failed =
            ScenarioResult.fromSteps(
                "Add two",
                listOf(
                    StepResult(
                        StepKeyword.WHEN,
                        "I add 2",
                        StepStatus.FAILED,
                        IllegalStateException("boom"),
                    ),
                ),
            )

        val lines = render(feature, listOf(passed, failed), color = true)

        assertTrue(lines.any { it.contains("\u001B[32m") }, "expected green output: $lines")
        assertTrue(lines.any { it.contains("\u001B[31m") }, "expected red output: $lines")
        assertTrue(lines.any { it.contains("\u001B[0m") }, "expected reset codes: $lines")
    }

    @Test
    fun streamsFeatureAsScenariosRun() {
        val lines = mutableListOf<String>()
        val reporter = ConsoleReporter(color = false) { line -> lines += line }
        val scenario = feature.scenarios.single()
        val steps =
            listOf(
                StepResult(StepKeyword.GIVEN, "I have 0 items", StepStatus.PASSED),
                StepResult(StepKeyword.WHEN, "I add 1", StepStatus.PASSED),
                StepResult(StepKeyword.THEN, "I have 1 items", StepStatus.PASSED),
            )
        val result = ScenarioResult.fromSteps("Add one", steps, listOf("fast"))

        reporter.onFeatureStart(feature)
        reporter.onScenarioStart(scenario)
        steps.forEach { reporter.onStepResult(it) }
        reporter.onScenarioResult(result)
        reporter.onFeatureFinish(feature, listOf(result))

        assertEquals(
            listOf(
                "@smoke",
                "Feature: Counting",
                "  A small feature.",
                "",
                "  @fast",
                "  Scenario: Add one",
                "    ✔ Given I have 0 items",
                "    ✔ When I add 1",
                "    ✔ Then I have 1 items",
                "",
                "1 scenario (1 passed)",
            ),
            lines,
        )
    }

    @Test
    fun reportsFeatureResult() {
        val result =
            ScenarioResult.fromSteps(
                "Add one",
                listOf(StepResult(StepKeyword.GIVEN, "I have 0 items", StepStatus.PASSED)),
                listOf("fast"),
            )
        val lines = mutableListOf<String>()
        ConsoleReporter(color = false) { line -> lines += line }
            .report(feature, FeatureResult("Counting", listOf(result)))

        assertEquals(
            listOf(
                "@smoke",
                "Feature: Counting",
                "  A small feature.",
                "",
                "  @fast",
                "  Scenario: Add one",
                "    ✔ Given I have 0 items",
                "",
                "1 scenario (1 passed)",
            ),
            lines,
        )
    }

    @Test
    fun defaultWriterReportsWithoutThrowing() {
        val result =
            ScenarioResult.fromSteps(
                "Add one",
                listOf(StepResult(StepKeyword.GIVEN, "I have 0 items", StepStatus.PASSED)),
            )

        ConsoleReporter(color = false).report(feature, listOf(result))
    }

    @Test
    fun printsRuleHeaderWhenStreaming() {
        val lines = mutableListOf<String>()
        val reporter = ConsoleReporter(color = false) { line -> lines += line }
        reporter.onRuleStart(Rule(name = "Adding"))
        assertEquals(listOf("", "  Rule: Adding"), lines)
    }

    @Test
    fun printsDocStringMediaType() {
        val result =
            ScenarioResult.fromSteps(
                "Add one",
                listOf(
                    StepResult(
                        StepKeyword.GIVEN,
                        "I have a doc string",
                        StepStatus.PASSED,
                        argument = DocString("hello", mediaType = "json"),
                    ),
                ),
            )
        val lines = render(feature, listOf(result))
        assertTrue(lines.contains("      \"\"\"json"))
        assertTrue(lines.contains("      hello"))
    }

    @Test
    fun printsErrorWithoutMessageUsingToString() {
        val result =
            ScenarioResult.fromSteps(
                "Add one",
                listOf(
                    StepResult(
                        StepKeyword.WHEN,
                        "I add 1",
                        StepStatus.FAILED,
                        IllegalStateException(),
                    ),
                ),
            )
        val lines = render(feature, listOf(result))
        assertTrue(lines.any { it.contains("IllegalStateException") })
    }

    @Test
    fun printsMultiLineErrorMessages() {
        val result =
            ScenarioResult.fromSteps(
                "Add one",
                listOf(
                    StepResult(
                        StepKeyword.WHEN,
                        "I add 1",
                        StepStatus.FAILED,
                        IllegalStateException("first\nsecond"),
                    ),
                ),
            )
        val lines = render(feature, listOf(result))
        assertTrue(lines.contains("      first"))
        assertTrue(lines.contains("      second"))
    }

    @Test
    fun usesRedSummaryWhenScenarioIsUndefined() {
        val result =
            ScenarioResult.fromSteps(
                "Missing",
                listOf(StepResult(StepKeyword.GIVEN, "I have 0 items", StepStatus.UNDEFINED)),
            )
        val lines = render(feature, listOf(result), color = true)
        assertTrue(lines.any { it.contains("\u001B[31m") && it.contains("1 scenario") })
    }

    @Test
    fun printsStarAndButStepLabels() {
        val result =
            ScenarioResult.fromSteps(
                "Labels",
                listOf(
                    StepResult(StepKeyword.STAR, "I have 0 items", StepStatus.PASSED),
                    StepResult(StepKeyword.BUT, "I have 1 items", StepStatus.PASSED),
                ),
            )
        val lines = render(feature, listOf(result))
        assertTrue(lines.contains("    ✔ * I have 0 items"))
        assertTrue(lines.contains("    ✔ But I have 1 items"))
    }

    @Test
    fun printsDataTableRows() {
        val result =
            ScenarioResult.fromSteps(
                "Table",
                listOf(
                    StepResult(
                        StepKeyword.GIVEN,
                        "I have a table",
                        StepStatus.PASSED,
                        argument = DataTable(listOf(listOf("a", "b"), listOf("1", "2"))),
                    ),
                ),
            )
        val lines = render(feature, listOf(result))
        assertTrue(lines.contains("      | a | b |"))
        assertTrue(lines.contains("      | 1 | 2 |"))
    }
}
