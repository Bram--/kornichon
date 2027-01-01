package org.audux.kornichon.compose

import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.TestResult
import org.audux.kornichon.Reporter
import org.audux.kornichon.ScenarioResult
import org.audux.kornichon.ScenarioStatus
import org.audux.kornichon.StepResult
import org.audux.kornichon.StreamingReporter
import org.audux.kornichon.TagFilter
import org.audux.kornichon.compose.screenshots.ScreenshotConfig
import org.audux.kornichon.compose.screenshots.ScreenshotTransport
import org.audux.kornichon.expressions.gherkin.Feature
import org.audux.kornichon.expressions.gherkin.GherkinParser
import org.audux.kornichon.expressions.gherkin.Rule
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

    private class InMemoryTransport : ScreenshotTransport {
        val files = mutableMapOf<String, ByteArray>()
        val outputs = mutableMapOf<String, ByteArray>()

        override suspend fun read(path: String): ByteArray? = files[path]

        override suspend fun write(path: String, bytes: ByteArray) {
            files[path] = bytes
        }

        override suspend fun writeOutput(path: String, bytes: ByteArray) {
            outputs[path] = bytes
        }
    }

    private fun greetingRegistry() = composeSteps {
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
    fun runsRuleScenariosAndOutlinesWithBackground(): TestResult {
        val ruleFeature =
            GherkinParser.parse(
                """
                Feature: Rules
                  Rule: Greeting
                    Background:
                      Given the greeting is shown
                    Scenario: Show greeting
                      Then the greeting reads "Hello"
                    Scenario Outline: Show <text>
                      Then the greeting reads "<text>"
                      Examples:
                        | text  |
                        | Hello |
                """
                    .trimIndent(),
            )
        val events = mutableListOf<String>()
        val reporter =
            object : StreamingReporter {
                override fun report(feature: Feature, results: List<ScenarioResult>) = Unit

                override fun onRuleStart(rule: Rule) {
                    events += "rule:${rule.name}"
                }
            }
        return ComposeScenarioRunner(greetingRegistry()).run(ruleFeature, reporter = reporter) {
            results ->
            assertEquals(listOf("Show greeting", "Show Hello [Hello]"), results.map { it.name })
            assertTrue(results.all { it.status == ScenarioStatus.PASSED }, results.toString())
            assertTrue(results.all { it.ruleName == "Greeting" })
            assertEquals(listOf("rule:Greeting"), events)
        }
    }

    @Test
    fun runsTopLevelOutlineExamples(): TestResult {
        val outlineFeature =
            GherkinParser.parse(
                """
                Feature: Greeting
                  Scenario Outline: Show <text>
                    Given the greeting is shown
                    Then the greeting reads "<text>"
                    Examples:
                      | text  |
                      | Hello |
                """
                    .trimIndent(),
            )
        return ComposeScenarioRunner(greetingRegistry()).run(outlineFeature) { results ->
            assertEquals(listOf("Show Hello [Hello]"), results.map { it.name })
            assertTrue(results.single().status == ScenarioStatus.PASSED, results.toString())
        }
    }

    @Test
    fun reportsAllScenariosToBatchReporter(): TestResult {
        val multiFeature =
            GherkinParser.parse(
                """
                Feature: Greeting
                  Scenario: One
                    Given the greeting is shown
                  Scenario: Two
                    Given the greeting is shown
                """
                    .trimIndent(),
            )
        val registry = composeSteps {
            Given("the greeting is shown") {
                composeTest.setContent { Text(text = "Hello") }
            }
        }
        var reported: List<ScenarioResult>? = null
        return ComposeScenarioRunner(registry).run(
            multiFeature,
            reporter = Reporter { _, results -> reported = results },
        ) { results ->
            assertEquals(2, results.size)
            assertEquals(results, reported)
        }
    }

    @Test
    fun recordsFailureScreenshotForFailingScenario(): TestResult {
        val transport = InMemoryTransport()
        val config =
            ScreenshotConfig(directory = "goldens", platform = "test", transport = transport)
        val failingFeature =
            GherkinParser.parse(
                """
                @screenshot
                Feature: Greeting
                  Scenario: Fails
                    Given the greeting is shown
                    Then the greeting reads "Goodbye"
                """
                    .trimIndent(),
            )
        return ComposeScenarioRunner(greetingRegistry(), config).run(failingFeature) { results ->
            assertEquals(1, results.size)
            assertEquals(ScenarioStatus.FAILED, results.single().status)
            assertTrue(transport.outputs.containsKey("failures/test/greeting.png"))
        }
    }

    @Test
    fun capturesScreenshotForLastExecutedScenarioWhenLaterScenarioIsSkipped(): TestResult {
        val transport = InMemoryTransport()
        val config =
            ScreenshotConfig(
                directory = "goldens",
                platform = "test",
                update = true,
                transport = transport,
            )
        val taggedFeature =
            GherkinParser.parse(
                """
                @screenshot
                Feature: Greeting
                  @fast
                  Scenario: Show greeting
                    Given the greeting is shown
                    Then the greeting reads "Hello"
                  @slow
                  Scenario: Skipped
                    Given the greeting is shown
                """
                    .trimIndent(),
            )
        return ComposeScenarioRunner(greetingRegistry(), config).run(
            taggedFeature,
            TagFilter.parse("@fast"),
        ) { results ->
            assertEquals(2, results.size)
            assertTrue(transport.files.containsKey("test/greeting.png"))
        }
    }

    @Test
    fun capturesScreenshotForCustomTag(): TestResult {
        val transport = InMemoryTransport()
        val config =
            ScreenshotConfig(
                directory = "goldens",
                platform = "test",
                update = true,
                tag = "visual",
                transport = transport,
            )
        val visualFeature =
            GherkinParser.parse(
                """
                @visual
                Feature: Greeting
                  Scenario: Show greeting
                    Given the greeting is shown
                    Then the greeting reads "Hello"
                """
                    .trimIndent(),
            )
        return ComposeScenarioRunner(greetingRegistry(), config).run(visualFeature) { results ->
            assertEquals(1, results.size)
            assertTrue(transport.files.containsKey("test/greeting.png"))
        }
    }

    @Test
    fun runOrThrowPassesWhenAllScenariosPass(): TestResult =
        ComposeScenarioRunner(greetingRegistry()).runOrThrow(feature)

    @Test
    fun failureMessageListsFailedAndUndefinedScenarios() {
        val results =
            listOf(
                ScenarioResult(
                    name = "Show greeting",
                    status = ScenarioStatus.FAILED,
                    failingStep = "Then the greeting reads \"Hello\"",
                    error = AssertionError("expected Hello but was Goodbye"),
                ),
                ScenarioResult(
                    name = "Undefined",
                    status = ScenarioStatus.UNDEFINED,
                    failingStep = "Given an unknown step",
                ),
                ScenarioResult(name = "Skipped", status = ScenarioStatus.SKIPPED),
            )
        val message = failureMessage(feature, results)
        assertNotNull(message)
        assertTrue(message.contains("Feature 'Greeting'"))
        assertTrue(message.contains("failed with 2 failing scenarios"))
        assertTrue(message.contains("Scenario 'Show greeting' FAILED"))
        assertTrue(message.contains("expected Hello but was Goodbye"))
        assertTrue(message.contains("Scenario 'Undefined' UNDEFINED"))
        assertTrue(message.contains("no step definition matched"))
        assertFalse(message.contains("Skipped"))
    }

    @Test
    fun failureMessageReturnsNullWhenAllScenariosPassOrAreSkipped() {
        val results =
            listOf(
                ScenarioResult(name = "Passed", status = ScenarioStatus.PASSED),
                ScenarioResult(name = "Skipped", status = ScenarioStatus.SKIPPED),
            )
        assertNull(failureMessage(feature, results))
    }

    @Test
    fun failureMessageIncludesRuleName() {
        val results =
            listOf(
                ScenarioResult(
                    name = "Show greeting",
                    status = ScenarioStatus.FAILED,
                    failingStep = "Then the greeting reads \"Hello\"",
                    ruleName = "Greeting",
                ),
            )
        val message = failureMessage(feature, results)
        assertNotNull(message)
        assertTrue(message.contains("Rule 'Greeting' / Scenario 'Show greeting'"))
    }

    @Test
    fun failureMessageIncludesOutlineExampleName() {
        val results =
            listOf(
                ScenarioResult(
                    name = "Show Hello [Hello]",
                    status = ScenarioStatus.UNDEFINED,
                    failingStep = "Then the greeting reads \"Hello\"",
                ),
            )
        val message = failureMessage(feature, results)
        assertNotNull(message)
        assertTrue(message.contains("Scenario 'Show Hello [Hello]' UNDEFINED"))
    }
}
