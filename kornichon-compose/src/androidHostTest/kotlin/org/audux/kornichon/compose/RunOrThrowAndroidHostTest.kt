package org.audux.kornichon.compose

import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import org.audux.kornichon.expressions.gherkin.GherkinParser

@OptIn(ExperimentalTestApi::class)
class RunOrThrowAndroidHostTest : ComposeTestBase() {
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
    fun runOrThrowThrowsAssertionErrorOnFailingScenario() {
        val error =
            assertFailsWith<AssertionError> {
                ComposeScenarioRunner(registry).runOrThrow(failingFeature)
            }
        val message = error.message
        assertNotNull(message)
        assertTrue(message.contains("Feature 'Greeting'"))
        assertTrue(message.contains("Scenario 'Fails' FAILED"))
        assertTrue(message.contains("the greeting reads \"Goodbye\""))
        assertNotNull(error.cause)
    }
}
