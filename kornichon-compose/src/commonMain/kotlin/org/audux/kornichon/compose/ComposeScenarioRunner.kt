package org.audux.kornichon.compose

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlinx.coroutines.test.TestResult
import org.audux.kornichon.Reporter
import org.audux.kornichon.ScenarioResult
import org.audux.kornichon.StepRegistry
import org.audux.kornichon.StepResult
import org.audux.kornichon.StepStatus
import org.audux.kornichon.StreamingReporter
import org.audux.kornichon.TagFilter
import org.audux.kornichon.executeScenario
import org.audux.kornichon.expressions.gherkin.Feature
import org.audux.kornichon.expressions.gherkin.Scenario
import org.audux.kornichon.expressions.gherkin.ScenarioOutline
import org.audux.kornichon.expressions.gherkin.Step

/**
 * A world that exposes the active [ComposeUiTest] scope to step bodies.
 *
 * Step definitions that need to interact with the UI read [composeTest] inside their body. The
 * scope is only valid while the scenario is running.
 */
@OptIn(ExperimentalTestApi::class)
public class ComposeWorld {
    private var test: ComposeUiTest? = null

    /** The active Compose UI test scope. */
    public val composeTest: ComposeUiTest
        get() =
            test
                ?: error(
                    "ComposeUiTest is not available. Step bodies may only use it while a scenario runs.",
                )

    internal fun bind(test: ComposeUiTest) {
        this.test = test
    }

    internal fun unbind() {
        this.test = null
    }
}

/**
 * Runs Gherkin scenarios inside a Compose UI test, creating a fresh [ComposeWorld] per scenario.
 *
 * Each scenario is executed inside [runComposeUiTest], so step bodies can use the Compose UI test
 * APIs (`onNodeWithTag`, `performClick`, …) through [ComposeWorld.composeTest].
 */
public class ComposeScenarioRunner(
    private val registry: StepRegistry<ComposeWorld>,
) {
    /**
     * Runs every scenario in [feature] that satisfies [tagFilter] inside a Compose UI test.
     *
     * Each scenario runs in its own [runComposeUiTest] environment. On JVM and Native this function
     * runs the scenarios synchronously and invokes [onResults] before returning. On wasmJs
     * [runComposeUiTest] returns a `Promise`, so the scenarios run asynchronously: return the
     * [TestResult] from the test function and assert inside [onResults].
     *
     * @param feature the parsed feature.
     * @param tagFilter the tag filter; defaults to [TagFilter.all].
     * @param reporter optional reporter that receives the scenario results. A [StreamingReporter]
     *   receives events as each scenario and step finishes; other reporters receive the results
     *   once every scenario has finished.
     * @param onResults called with the per-scenario results once every scenario has finished.
     * @return a [TestResult] that completes when every scenario and [onResults] have finished.
     */
    @OptIn(ExperimentalTestApi::class)
    public fun run(
        feature: Feature,
        tagFilter: TagFilter = TagFilter.all,
        reporter: Reporter? = null,
        onResults: (List<ScenarioResult>) -> Unit,
    ): TestResult {
        registry.freeze()
        val streaming = reporter as? StreamingReporter
        val scenarios = buildList {
            addAll(feature.scenarios)
            feature.outlines.forEach { outline -> addAll(expandOutline(outline)) }
        }
        val results = mutableListOf<ScenarioResult>()
        var chain = resolvedTestResult()
        if (streaming != null) {
            chain = chain.thenRun {
                streaming.onFeatureStart(feature)
                resolvedTestResult()
            }
        }
        scenarios.forEach { scenario ->
            chain = chain.thenRun {
                runScenario(scenario, tagFilter, streaming) { result -> results += result }
            }
        }
        return chain.thenRun {
            val snapshot = results.toList()
            if (streaming != null) {
                streaming.onFeatureFinish(feature, snapshot)
            } else {
                reporter?.report(feature, snapshot)
            }
            onResults(snapshot)
            resolvedTestResult()
        }
    }

    @OptIn(ExperimentalTestApi::class)
    private fun runScenario(
        scenario: Scenario,
        tagFilter: TagFilter,
        reporter: StreamingReporter?,
        onResult: (ScenarioResult) -> Unit,
    ): TestResult {
        reporter?.onScenarioStart(scenario)
        if (!tagFilter.matches(scenario.tags.toSet())) {
            val steps = scenario.steps.map { StepResult(it.keyword, it.text, StepStatus.SKIPPED) }
            steps.forEach { reporter?.onStepResult(it) }
            val result = ScenarioResult.fromSteps(scenario.name, steps, scenario.tags)
            reporter?.onScenarioResult(result)
            onResult(result)
            return resolvedTestResult()
        }
        var result = ScenarioResult.fromSteps(scenario.name, emptyList(), scenario.tags)
        return runComposeUiTest {
            val world = ComposeWorld()
            world.bind(this)
            try {
                result = executeSteps(scenario, world) { step -> reporter?.onStepResult(step) }
            } finally {
                world.unbind()
            }
        }
            .thenRun {
                reporter?.onScenarioResult(result)
                onResult(result)
                resolvedTestResult()
            }
    }

    /**
     * Matches and runs [scenario]'s steps against [world].
     *
     * Kept separate from [runScenario] so the step-matching logic can be tested without a Compose
     * UI test environment.
     */
    internal fun executeSteps(
        scenario: Scenario,
        world: ComposeWorld,
        onStep: (StepResult) -> Unit = {},
    ): ScenarioResult = executeScenario(scenario, registry, world, onStep = onStep)

    internal fun expandOutline(outline: ScenarioOutline): List<Scenario> =
        outline.examples.map { row ->
            val values = outline.exampleHeaders.zip(row).toMap()
            val steps =
                outline.steps.map { step ->
                    Step(step.keyword, substitute(step.text, values), step.line)
                }
            Scenario(
                name = "${outline.name} [${row.joinToString(", ")}]",
                steps = steps,
                tags = outline.tags,
                line = outline.line,
            )
        }

    internal fun substitute(text: String, values: Map<String, String>): String {
        var result = text
        values.forEach { (key, value) ->
            result = result.replace("<$key>", value)
        }
        return result
    }
}
