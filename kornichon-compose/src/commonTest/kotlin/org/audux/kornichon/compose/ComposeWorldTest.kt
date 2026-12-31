package org.audux.kornichon.compose

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.MainTestClock
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.unit.Density
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.test.TestResult
import org.audux.kornichon.ScenarioStatus
import org.audux.kornichon.StepStatus
import org.audux.kornichon.TagFilter
import org.audux.kornichon.expand
import org.audux.kornichon.expressions.gherkin.Examples
import org.audux.kornichon.expressions.gherkin.GherkinParser
import org.audux.kornichon.expressions.gherkin.Scenario
import org.audux.kornichon.expressions.gherkin.ScenarioOutline
import org.audux.kornichon.expressions.gherkin.Step
import org.audux.kornichon.expressions.gherkin.StepKeyword

/**
 * Pure-logic tests for the Compose adapter that run on every target, including the Android host.
 * The UI-driving tests live in [ComposeScenarioRunnerTest] and run on every target too, under
 * Robolectric on the Android host.
 */
@OptIn(ExperimentalTestApi::class)
class ComposeWorldTest {
    @Test
    fun composeTestIsUnavailableBeforeBinding() {
        val world = ComposeWorld()
        assertFailsWith<IllegalStateException> { world.composeTest }
    }

    @Test
    fun skipsScenariosThatDoNotMatchTheTagFilter(): TestResult {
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
        return runner.run(feature, TagFilter.parse("@fast")) { results ->
            assertEquals(1, results.size)
            assertTrue(results.single().status == ScenarioStatus.SKIPPED)
        }
    }

    @Test
    fun composeTestIsUnavailableAfterUnbinding() {
        val world = ComposeWorld()
        world.unbind()
        assertFailsWith<IllegalStateException> { world.composeTest }
    }

    @Test
    fun composeTestIsAvailableWhileBound() {
        val world = ComposeWorld()
        val test = FakeComposeUiTest()
        world.bind(test)
        assertSame(test, world.composeTest)
        world.unbind()
        assertFailsWith<IllegalStateException> { world.composeTest }
    }

    @Test
    fun runsAnEmptyFeature(): TestResult {
        val feature = GherkinParser.parse("Feature: Empty")
        return ComposeScenarioRunner(composeSteps {}).run(feature) { results ->
            assertTrue(results.isEmpty())
        }
    }

    @Test
    fun expandsOutlineExamplesWithSubstitutedSteps() {
        val outline =
            ScenarioOutline(
                name = "Add",
                steps = listOf(Step(StepKeyword.WHEN, "I add <amount>", 1)),
                examples =
                    listOf(
                        Examples(
                            headers = listOf("amount"),
                            rows = listOf(listOf("1"), listOf("2")),
                        ),
                    ),
                tags = listOf("fast"),
                line = 3,
            )
        val expanded = outline.expand()
        assertEquals(listOf("Add [1]", "Add [2]"), expanded.map { it.name })
        assertEquals(listOf("I add 1", "I add 2"), expanded.map { it.steps.single().text })
        assertTrue(expanded.all { it.tags == listOf("fast") })
    }

    @Test
    fun skipsOutlineExamplesThatDoNotMatchTheTagFilter(): TestResult {
        val feature =
            GherkinParser.parse(
                """
                Feature: Greeting
                  @slow
                  Scenario Outline: Show greeting
                    Given the greeting is "<text>"
                    Then the greeting reads "<text>"

                    Examples:
                      | text  |
                      | Hello |
                      | World |
                """
                    .trimIndent(),
            )
        val registry = composeSteps {
            Given("the greeting is {string}") { _: String -> }
            Then("the greeting reads {string}") { _: String -> }
        }
        return ComposeScenarioRunner(registry).run(feature, TagFilter.parse("@fast")) { results ->
            assertEquals(
                listOf("Show greeting [Hello]", "Show greeting [World]"),
                results.map { it.name },
            )
            assertTrue(results.all { it.status == ScenarioStatus.SKIPPED }, results.toString())
        }
    }

    @Test
    fun executeStepsReportsPassedUndefinedAndFailed() {
        val calls = mutableListOf<String>()
        val registry = composeSteps {
            Given("a passing step") { calls += "passing" }
            Given("a failing step") { error("boom") }
        }
        registry.freeze()
        val runner = ComposeScenarioRunner(registry)
        val world = ComposeWorld()

        val passed =
            runner.executeSteps(
                Scenario(
                    name = "Passed",
                    steps = listOf(Step(StepKeyword.GIVEN, "a passing step", 1)),
                ),
                world,
            )
        assertEquals(ScenarioStatus.PASSED, passed.status)
        assertEquals(listOf(StepStatus.PASSED), passed.steps.map { it.status })
        assertEquals(listOf("passing"), calls)

        val undefined =
            runner.executeSteps(
                Scenario(
                    name = "Undefined",
                    steps = listOf(Step(StepKeyword.GIVEN, "a missing step", 1)),
                ),
                world,
            )
        assertEquals(ScenarioStatus.UNDEFINED, undefined.status)
        assertEquals(listOf(StepStatus.UNDEFINED), undefined.steps.map { it.status })
        assertEquals("a missing step", undefined.failingStep)

        val failed =
            runner.executeSteps(
                Scenario(
                    name = "Failed",
                    steps = listOf(Step(StepKeyword.GIVEN, "a failing step", 1)),
                ),
                world,
            )
        assertEquals(ScenarioStatus.FAILED, failed.status)
        assertEquals(listOf(StepStatus.FAILED), failed.steps.map { it.status })
        assertEquals("a failing step", failed.failingStep)
        assertNotNull(failed.error)
    }

    @Test
    fun composeStepsDslRegistersEveryKeywordAndArgumentOverload() {
        val calls = mutableListOf<String>()
        val registry = composeSteps {
            parameterType("shout", "[A-Z]+") { it.lowercase() }
            Given("a given step") { calls += "given" }
            Given("a given step with {int}") { value: Int -> calls += "given:$value" }
            When("a when step") { calls += "when" }
            When("a when step with {string}") { value: String -> calls += "when:$value" }
            Then("a then step") { calls += "then" }
            Then("a then step with {int}") { value: Int -> calls += "then:$value" }
            And("an and step") { calls += "and" }
            And("an and step with {shout}") { value: String -> calls += "and:$value" }
        }
        registry.freeze()
        val world = ComposeWorld()
        val inputs =
            listOf(
                "a given step",
                "a given step with 1",
                "a when step",
                "a when step with \"hello\"",
                "a then step",
                "a then step with 2",
                "an and step",
                "an and step with LOUD",
            )
        inputs.forEach { text ->
            val match = requireNotNull(registry.find(text)) { "No step matched '$text'" }
            match.first.body(world, match.second, null)
        }
        assertEquals(
            listOf(
                "given",
                "given:1",
                "when",
                "when:hello",
                "then",
                "then:2",
                "and",
                "and:loud",
            ),
            calls,
        )
    }

    @Test
    fun composeStepsDslRegistersButAndContextOverloads() {
        val calls = mutableListOf<String>()
        val registry = composeSteps {
            But("a but step") { calls += "but" }
            But("a but step with {int}") { value: Int -> calls += "but:$value" }
            GivenWithContext("a given context") { context -> calls += "given:${context.argument}" }
            WhenWithContext("a when context") { context -> calls += "when:${context.argument}" }
            ThenWithContext("a then context") { context -> calls += "then:${context.argument}" }
            AndWithContext("an and context") { context -> calls += "and:${context.argument}" }
            ButWithContext("a but context") { context -> calls += "but:${context.argument}" }
        }
        registry.freeze()
        val world = ComposeWorld()
        val inputs =
            listOf(
                "a but step",
                "a but step with 1",
                "a given context",
                "a when context",
                "a then context",
                "an and context",
                "a but context",
            )
        inputs.forEach { text ->
            val match = requireNotNull(registry.find(text)) { "No step matched '$text'" }
            match.first.body(world, match.second, null)
        }
        assertEquals(
            listOf("but", "but:1", "given:null", "when:null", "then:null", "and:null", "but:null"),
            calls,
        )
    }
}

/** A [ComposeUiTest] that is only used to verify [ComposeWorld] binding. */
@OptIn(ExperimentalTestApi::class)
@Suppress("PARAMETER_NAME_CHANGED_ON_OVERRIDE")
private class FakeComposeUiTest : ComposeUiTest {
    override val density: Density
        get() = error("unused")

    override val mainClock: MainTestClock
        get() = error("unused")

    override fun <T> runOnUiThread(action: () -> T): T = error("unused")

    override fun <T> runOnIdle(action: () -> T): T = error("unused")

    override fun <T> runWithoutImplicitWait(action: () -> T): T = error("unused")

    override fun waitForIdle() = error("unused")

    override suspend fun awaitIdle() = error("unused")

    override fun waitUntil(
        conditionDescription: String?,
        timeoutMillis: Long,
        condition: () -> Boolean,
    ) = error("unused")

    override fun setContent(block: @Composable () -> Unit) = error("unused")

    override fun hasPendingWork(): Boolean = error("unused")

    override fun onNode(
        matcher: SemanticsMatcher,
        useUnmergedTree: Boolean,
    ): SemanticsNodeInteraction = error("unused")

    override fun onAllNodes(
        matcher: SemanticsMatcher,
        useUnmergedTree: Boolean,
    ): SemanticsNodeInteractionCollection = error("unused")
}
