package org.audux.kornichon.compose

import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import org.audux.kornichon.ScenarioStatus
import org.audux.kornichon.expressions.gherkin.GherkinParser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ComposeScenarioRunnerTest : ComposeTestBase() {
    private val feature = GherkinParser.parse(
        """
        Feature: Greeting
          Scenario: Show greeting
            Given the greeting is shown
            Then the greeting reads "Hello"
        """.trimIndent(),
    )

    @Test
    fun runsScenarioInsideComposeUiTest() {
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
        val runner = ComposeScenarioRunner(registry)
        val results = runner.run(feature)
        assertEquals(1, results.size)
        assertTrue(results.single().status == ScenarioStatus.PASSED, results.single().toString())
    }
}
