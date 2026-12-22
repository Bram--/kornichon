package org.audux.kornichon.samples.login

import org.audux.kornichon.ScenarioStatus
import org.audux.kornichon.compose.ComposeScenarioRunner
import org.audux.kornichon.expressions.gherkin.GherkinParser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LoginFeatureTest : SampleComposeTestBase() {
    @Test
    fun runsTheLoginFeature() {
        val feature = GherkinParser.parse(GeneratedFeatures.Login)
        val runner = ComposeScenarioRunner(loginSteps)
        val results = runner.run(feature)
        // 2 scenarios + 2 outline examples.
        assertEquals(4, results.size)
        results.forEach { result ->
            assertTrue(
                result.status == ScenarioStatus.PASSED,
                "Scenario '${result.name}' was ${result.status} at step '${result.failingStep}'",
            )
        }
    }
}
