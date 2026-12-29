package org.audux.kornichon.compose

import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.TestResult
import org.audux.kornichon.Reporter
import org.audux.kornichon.ScenarioResult
import org.audux.kornichon.ScenarioStatus
import org.audux.kornichon.StepResult
import org.audux.kornichon.StreamingReporter
import org.audux.kornichon.expressions.gherkin.Feature
import org.audux.kornichon.expressions.gherkin.GherkinParser
import org.audux.kornichon.expressions.gherkin.Scenario

@OptIn(ExperimentalTestApi::class)
class ComposeScenarioRunnerTest : ComposeTestBase() {
    private val feature =
        GherkinParser.parse(
            """
            Feature: Greeting
              Scenario: Show greeting
                Given the greeting is shown
                Then the greeting reads "Hello"
            """
                .trimIndent(),
        )

    @Test
    fun runsScenarioInsideComposeUiTest(): TestResult {
        var givenRan = false
        var thenRan = false
        val registry = composeSteps {
            Given("the greeting is shown") {
                givenRan = true
                composeTest.setContent {
                    Text(text = "Hello", modifier = Modifier.testTag("greeting"))
                }
            }
            Then("the greeting reads {string}") { expected: String ->
                thenRan = true
                composeTest.onNodeWithTag("greeting").assertTextEquals(expected)
            }
        }
        val runner = ComposeScenarioRunner(registry)
        var reported: List<ScenarioResult>? = null
        return runner.run(
            feature,
            reporter = Reporter { _, results -> reported = results },
        ) { results ->
            assertEquals(1, results.size)
            assertEquals(results, reported)
            assertTrue(
                results.single().status == ScenarioStatus.PASSED,
                results.single().toString(),
            )
            assertTrue(givenRan, "Given step did not run")
            assertTrue(thenRan, "Then step did not run")
        }
    }

    @Test
    fun streamsEventsToStreamingReporter(): TestResult {
        val events = mutableListOf<String>()
        val registry = composeSteps {
            Given("the greeting is shown") {
                composeTest.setContent {
                    Text(text = "Hello", modifier = Modifier.testTag("greeting"))
                }
            }
            Then("the greeting reads {string}") { expected: String ->
                composeTest.onNodeWithTag("greeting").assertTextEquals(expected)
            }
        }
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
                    events += "result:${result.status}"
                }

                override fun onFeatureFinish(feature: Feature, results: List<ScenarioResult>) {
                    events += "finish:${results.size}"
                }
            }
        return ComposeScenarioRunner(registry).run(feature, reporter = reporter) { results ->
            assertEquals(1, results.size)
            assertEquals(
                listOf(
                    "feature:Greeting",
                    "scenario:Show greeting",
                    "step:the greeting is shown:PASSED",
                    "step:the greeting reads \"Hello\":PASSED",
                    "result:PASSED",
                    "finish:1",
                ),
                events,
            )
        }
    }
}
