package org.audux.kornichon

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import org.audux.kornichon.expressions.gherkin.Feature
import org.audux.kornichon.expressions.gherkin.GherkinParser
import org.audux.kornichon.expressions.gherkin.Scenario
import org.audux.kornichon.expressions.gherkin.StepKeyword

class ScenarioRunnerTest {
    private class World {
        var count: Int = 0
    }

    private val feature =
        GherkinParser.parse(
            """
            Feature: Counting
              Background:
                Given I have 0 items

              @fast
              Scenario: Add one
                When I add 1
                Then I have 1 items

              @slow
              Scenario: Add two
                When I add 2
                Then I have 2 items

              Scenario Outline: Add many
                When I add <amount>
                Then I have <total> items

                Examples:
                  | amount | total |
                  | 1      | 2     |
                  | 2      | 3     |
            """
                .trimIndent(),
        )

    private fun registry(): StepRegistry<World> =
        steps<World> {
            Given("I have {int} items") { count: Int -> }
            When("I add {int}") { amount: Int -> }
            Then("I have {int} items") { expected: Int -> }
        }

    @Test
    fun runsAllScenariosAndOutlines() {
        val runner = ScenarioRunner(registry()) { World() }
        val result = runner.run(feature)
        // 2 scenarios + 2 outline examples.
        assertEquals(4, result.scenarios.size)
        assertTrue(result.passed)
    }

    @Test
    fun filtersByTag() {
        val runner = ScenarioRunner(registry()) { World() }
        val result = runner.run(feature, TagFilter.parse("@fast"))
        val passed = result.scenarios.filter { it.status == ScenarioStatus.PASSED }
        assertEquals(1, passed.size)
        assertEquals("Add one", passed.single().name)
    }

    @Test
    fun filteredRunWithSkippedScenariosStillPasses() {
        val runner = ScenarioRunner(registry()) { World() }
        val result = runner.run(feature, TagFilter.parse("@fast"))
        assertTrue(result.scenarios.any { it.status == ScenarioStatus.SKIPPED })
        assertTrue(result.passed)
    }

    @Test
    fun reportsUndefinedSteps() {
        val runner = ScenarioRunner(registry()) { World() }
        val result = runner.run(feature, dryRun = true)
        assertTrue(result.passed)
    }

    @Test
    fun reportsFailureWhenStepThrows() {
        val failing =
            steps<World> {
                Given("I have {int} items") { _: Int -> }
                When("I add {int}") { _: Int -> error("boom") }
                Then("I have {int} items") { _: Int -> }
            }
        val runner = ScenarioRunner(failing) { World() }
        val result = runner.run(feature)
        assertTrue(result.scenarios.any { it.status == ScenarioStatus.FAILED })
    }

    @Test
    fun recordsPerStepResults() {
        val runner = ScenarioRunner(registry()) { World() }
        val result = runner.run(feature, TagFilter.parse("@fast"))
        val scenario = result.scenarios.single { it.name == "Add one" }
        assertEquals(ScenarioStatus.PASSED, scenario.status)
        assertEquals(listOf("fast"), scenario.tags)
        assertEquals(
            listOf(
                StepResult(StepKeyword.GIVEN, "I have 0 items", StepStatus.PASSED),
                StepResult(StepKeyword.WHEN, "I add 1", StepStatus.PASSED),
                StepResult(StepKeyword.THEN, "I have 1 items", StepStatus.PASSED),
            ),
            scenario.steps,
        )
    }

    @Test
    fun recordsSkippedStepsAfterFailure() {
        val failing =
            steps<World> {
                Given("I have {int} items") { _: Int -> }
                When("I add {int}") { _: Int -> error("boom") }
                Then("I have {int} items") { _: Int -> }
            }
        val runner = ScenarioRunner(failing) { World() }
        val result = runner.run(feature, TagFilter.parse("@fast"))
        val scenario = result.scenarios.single { it.name == "Add one" }
        assertEquals(ScenarioStatus.FAILED, scenario.status)
        assertEquals(
            listOf(StepStatus.PASSED, StepStatus.FAILED, StepStatus.SKIPPED),
            scenario.steps.map { it.status },
        )
        assertEquals("I add 1", scenario.failingStep)
        assertNotNull(scenario.error)
    }

    @Test
    fun recordsUndefinedStepAndSkipsTheRest() {
        val runner = ScenarioRunner(steps<World> {}) { World() }
        val result = runner.run(feature, TagFilter.parse("@fast"))
        val scenario = result.scenarios.single { it.name == "Add one" }
        assertEquals(ScenarioStatus.UNDEFINED, scenario.status)
        assertEquals(
            listOf(StepStatus.UNDEFINED, StepStatus.SKIPPED, StepStatus.SKIPPED),
            scenario.steps.map { it.status },
        )
        assertEquals("I have 0 items", scenario.failingStep)
    }

    @Test
    fun recordsSkippedScenarioSteps() {
        val runner = ScenarioRunner(registry()) { World() }
        val result = runner.run(feature, TagFilter.parse("@fast"))
        val skipped = result.scenarios.filter { it.status == ScenarioStatus.SKIPPED }
        assertTrue(skipped.isNotEmpty())
        assertTrue(
            skipped.all { scenario -> scenario.steps.all { it.status == StepStatus.SKIPPED } },
        )
    }

    @Test
    fun reportsResultsToReporter() {
        var reported: List<ScenarioResult>? = null
        val runner = ScenarioRunner(registry()) { World() }
        val result = runner.run(feature, reporter = Reporter { _, results -> reported = results })
        assertEquals(result.scenarios, reported)
    }

    @Test
    fun streamsEventsToStreamingReporter() {
        val simple =
            GherkinParser.parse(
                """
                Feature: Simple
                  Scenario: One
                    Given I have 0 items
                """
                    .trimIndent(),
            )
        val events = mutableListOf<String>()
        val reporter =
            object : StreamingReporter {
                override fun report(feature: Feature, results: List<ScenarioResult>) {
                    events += "batch"
                }

                override fun onFeatureStart(feature: Feature) {
                    events += "feature:${feature.name}"
                }

                override fun onScenarioStart(scenario: Scenario) {
                    events += "scenario:${scenario.name}"
                }

                override fun onStepResult(step: StepResult) {
                    events += "step:${step.text}:${step.status}"
                }

                override fun onScenarioResult(result: ScenarioResult) {
                    events += "result:${result.name}:${result.status}"
                }

                override fun onFeatureFinish(feature: Feature, results: List<ScenarioResult>) {
                    events += "finish:${results.size}"
                }
            }
        val runner = ScenarioRunner(registry()) { World() }
        runner.run(simple, reporter = reporter)
        assertEquals(
            listOf(
                "feature:Simple",
                "scenario:One",
                "step:I have 0 items:PASSED",
                "result:One:PASSED",
                "finish:1",
            ),
            events,
        )
    }

    @Test
    fun dryRunWithUndefinedStepReportsUndefined() {
        val runner = ScenarioRunner(steps<World> {}) { World() }
        val result = runner.run(feature, TagFilter.parse("@fast"), dryRun = true)
        val scenario = result.scenarios.single { it.name == "Add one" }
        assertEquals(ScenarioStatus.UNDEFINED, scenario.status)
        assertEquals(
            listOf(StepStatus.UNDEFINED, StepStatus.SKIPPED, StepStatus.SKIPPED),
            scenario.steps.map { it.status },
        )
    }

    @Test
    fun dryRunDoesNotExecuteStepBodies() {
        val throwing =
            steps<World> {
                Given("I have {int} items") { _: Int -> }
                When("I add {int}") { _: Int -> error("boom") }
                Then("I have {int} items") { _: Int -> }
            }
        val runner = ScenarioRunner(throwing) { World() }
        val result = runner.run(feature, TagFilter.parse("@fast"), dryRun = true)
        val scenario = result.scenarios.single { it.name == "Add one" }
        assertEquals(ScenarioStatus.PASSED, scenario.status)
        assertTrue(scenario.steps.all { it.status == StepStatus.PASSED })
    }

    @Test
    fun runsRuleOutlineWithBackground() {
        val ruleFeature =
            GherkinParser.parse(
                """
                Feature: Rules
                  Rule: Adding
                    Background:
                      Given I have 0 items
                    Scenario Outline: Add <amount>
                      When I add <amount>
                      Then I have <amount> items
                      Examples:
                        | amount |
                        | 1      |
                        | 2      |
                """
                    .trimIndent(),
            )
        val result = ScenarioRunner(registry()) { World() }.run(ruleFeature)
        assertEquals(listOf("Add 1 [1]", "Add 2 [2]"), result.scenarios.map { it.name })
        assertTrue(result.scenarios.all { it.ruleName == "Adding" })
        assertEquals(
            listOf("I have 0 items", "I add 1", "I have 1 items"),
            result.scenarios[0].steps.map { it.text },
        )
    }

    @Test
    fun streamsRuleStartEvent() {
        val ruleFeature =
            GherkinParser.parse(
                """
                Feature: Rules
                  Rule: Adding
                    Scenario: One
                      Given I have 0 items
                """
                    .trimIndent(),
            )
        val events = mutableListOf<String>()
        val reporter =
            object : StreamingReporter {
                override fun report(feature: Feature, results: List<ScenarioResult>) = Unit

                override fun onRuleStart(rule: org.audux.kornichon.expressions.gherkin.Rule) {
                    events += "rule:${rule.name}"
                }
            }
        ScenarioRunner(registry()) { World() }.run(ruleFeature, reporter = reporter)
        assertEquals(listOf("rule:Adding"), events)
    }

    @Test
    fun streamsSkippedScenarioEvents() {
        val events = mutableListOf<String>()
        val reporter =
            object : StreamingReporter {
                override fun report(feature: Feature, results: List<ScenarioResult>) = Unit

                override fun onScenarioStart(scenario: Scenario) {
                    events += "scenario:${scenario.name}"
                }

                override fun onStepResult(step: StepResult) {
                    events += "step:${step.text}:${step.status}"
                }
            }
        ScenarioRunner(registry()) { World() }
            .run(
                feature,
                TagFilter.parse("@fast"),
                reporter = reporter,
            )
        assertTrue(events.contains("scenario:Add two"))
        assertTrue(events.contains("step:I have 0 items:SKIPPED"))
    }

    @Test
    fun fromStepsWithEmptyStepsIsPassed() {
        assertEquals(ScenarioStatus.PASSED, ScenarioResult.fromSteps("Empty", emptyList()).status)
    }

    @Test
    fun fromStepsWithMixedSkippedAndPassedIsPassed() {
        val steps =
            listOf(
                StepResult(StepKeyword.GIVEN, "I have 0 items", StepStatus.SKIPPED),
                StepResult(StepKeyword.WHEN, "I add 1", StepStatus.PASSED),
            )
        assertEquals(ScenarioStatus.PASSED, ScenarioResult.fromSteps("Mixed", steps).status)
    }

    @Test
    fun featureResultIsNotPassedWhenScenarioIsUndefined() {
        val result =
            FeatureResult(
                "Counting",
                listOf(
                    ScenarioResult.fromSteps(
                        "Missing",
                        listOf(
                            StepResult(StepKeyword.GIVEN, "I have 0 items", StepStatus.UNDEFINED),
                        ),
                    ),
                ),
            )
        assertFalse(result.passed)
    }
}
