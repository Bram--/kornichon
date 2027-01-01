package org.audux.kornichon.compose

import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlinx.coroutines.test.TestResult
import org.audux.kornichon.expressions.gherkin.GherkinParser

@OptIn(ExperimentalTestApi::class, ExperimentalWasmJsInterop::class)
class RunOrThrowWasmJsTest : ComposeTestBase() {
    private val failingFeature =
        GherkinParser.parse(
            """
            Feature: Greeting
              Scenario: Fails
                Given the greeting is shown
                Then the greeting reads "Goodbye"
            """
                .trimIndent(),
        )

    private val registry = composeSteps {
        Given("the greeting is shown") {
            composeTest.setContent {
                Text(text = "Hello", modifier = Modifier.testTag("greeting"))
            }
        }
        Then("the greeting reads {string}") { expected: String ->
            composeTest.onNodeWithTag("greeting").assertTextEquals(expected)
        }
    }

    @Test
    fun runOrThrowRejectsOnFailingScenario(): TestResult {
        var rejected = false
        val result = ComposeScenarioRunner(registry).runOrThrow(failingFeature)
        return result
            .then(
                onFulfilled = {
                    error("Expected runOrThrow to fail")
                    resolvedTestResult()
                },
                onRejected = {
                    rejected = true
                    resolvedTestResult()
                },
            )
            .then(
                onFulfilled = {
                    assertTrue(rejected, "Expected runOrThrow to reject")
                    resolvedTestResult()
                },
            )
    }
}
