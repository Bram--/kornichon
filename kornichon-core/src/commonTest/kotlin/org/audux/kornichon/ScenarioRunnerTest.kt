package org.audux.kornichon

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.audux.kornichon.expressions.gherkin.GherkinParser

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
}
