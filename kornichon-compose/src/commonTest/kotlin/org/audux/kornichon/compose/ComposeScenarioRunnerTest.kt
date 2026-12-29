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
import org.audux.kornichon.ScenarioStatus
import org.audux.kornichon.expressions.gherkin.GherkinParser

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
        return runner.run(feature) { results ->
            assertEquals(1, results.size)
            assertTrue(
                results.single().status == ScenarioStatus.PASSED,
                results.single().toString(),
            )
            assertTrue(givenRan, "Given step did not run")
            assertTrue(thenRan, "Then step did not run")
        }
    }
}
