package org.audux.kornichon.samples.login

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.TestResult
import org.audux.kornichon.ConsoleReporter
import org.audux.kornichon.ScenarioStatus
import org.audux.kornichon.compose.ComposeScenarioRunner
import org.audux.kornichon.expressions.gherkin.GherkinParser

class LoginFeatureTest : SampleComposeTestBase() {
    @Test
    fun runsTheLoginFeature(): TestResult {
        val feature = GherkinParser.parse(Features.Login)
        val runner = ComposeScenarioRunner(loginSteps)
        return runner.run(feature, reporter = ConsoleReporter()) { results ->
            // 2 top-level scenarios + 1 rule scenario + 2 outline examples.
            assertEquals(5, results.size)
            results.forEach { result ->
                assertTrue(
                    result.status == ScenarioStatus.PASSED,
                    "Scenario '${result.name}' was ${result.status} at step '${result.failingStep}'",
                )
            }
        }
    }
}
