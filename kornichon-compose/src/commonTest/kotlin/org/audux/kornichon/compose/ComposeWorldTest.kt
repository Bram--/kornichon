package org.audux.kornichon.compose

import androidx.compose.ui.test.ExperimentalTestApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import org.audux.kornichon.ScenarioStatus
import org.audux.kornichon.expressions.gherkin.GherkinParser

/**
 * Pure-logic tests for the Compose adapter that run on every target, including the Android host.
 * The UI-driving test lives in [ComposeScenarioRunnerTest] and runs on iOS, wasmJs and devices.
 */
@OptIn(ExperimentalTestApi::class)
class ComposeWorldTest {
    @Test
    fun composeTestIsUnavailableBeforeBinding() {
        val world = ComposeWorld()
        assertFailsWith<IllegalStateException> { world.composeTest }
    }

    @Test
    fun skipsScenariosThatDoNotMatchTheTagFilter() {
        val feature =
            GherkinParser.parse(
                """
                Feature: Greeting
                  @slow
                  Scenario: Slow one
                    Given nothing happens
                """
                    .trimIndent(),
            )
        val registry = composeSteps {
            Given("nothing happens") {}
        }
        val runner = ComposeScenarioRunner(registry)
        val results = runner.run(feature, org.audux.kornichon.TagFilter.parse("@fast"))
        assertEquals(1, results.size)
        assertTrue(results.single().status == ScenarioStatus.SKIPPED)
    }
}
