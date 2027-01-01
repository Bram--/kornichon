package org.audux.kornichon.compose

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlinx.coroutines.test.TestResult
import org.audux.kornichon.FeatureResult
import org.audux.kornichon.Reporter
import org.audux.kornichon.ScenarioResult
import org.audux.kornichon.ScenarioStatus
import org.audux.kornichon.StepRegistry
import org.audux.kornichon.StepResult
import org.audux.kornichon.StepStatus
import org.audux.kornichon.StreamingReporter
import org.audux.kornichon.TagFilter
import org.audux.kornichon.compose.screenshots.ScreenshotConfig
import org.audux.kornichon.compose.screenshots.ScreenshotVerifier
import org.audux.kornichon.compose.screenshots.captureScreenshotPng
import org.audux.kornichon.executeScenario
import org.audux.kornichon.expand
import org.audux.kornichon.expressions.gherkin.Feature
import org.audux.kornichon.expressions.gherkin.Rule
import org.audux.kornichon.expressions.gherkin.Scenario
import org.audux.kornichon.expressions.gherkin.ScenarioOutline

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
 * APIs (`onNodeWithTag`, `performClick`, …) through [ComposeWorld.composeTest]. Scenarios, outlines
 * and rules run in declaration order; feature and rule backgrounds are prepended and tags are
 * inherited from the feature, rule, outline and examples block.
 */
public class ComposeScenarioRunner(
    private val registry: StepRegistry<ComposeWorld>,
    private val screenshots: ScreenshotConfig? = null,
) {
    private data class PlannedScenario(val scenario: Scenario, val rule: Rule?)

    private data class ScreenshotRequest(
        val featureName: String,
        val verifier: ScreenshotVerifier,
    )

    /**
     * Runs every scenario in [feature] that satisfies [tagFilter] inside a Compose UI test.
     *
     * Each scenario runs in its own [runComposeUiTest] environment. On JVM and Native this function
     * runs the scenarios synchronously and invokes [onResults] before returning. On wasmJs
     * [runComposeUiTest] returns a `Promise`, so the scenarios run asynchronously: return the
     * [TestResult] from the test function and assert inside [onResults].
     *
     * Do not wrap this call in `runTest` or another function returning [TestResult]:
     * `kotlinx-coroutines-test` forbids nesting `TestResult`-returning functions. Return the
     * [TestResult] from the test function instead.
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
        val planned = plan(feature)
        val screenshotRequest =
            screenshots
                ?.takeIf { feature.tags.contains(it.tag.removePrefix("@")) }
                ?.let { ScreenshotRequest(feature.name, ScreenshotVerifier(it)) }
        val lastExecutedIndex = planned.indexOfLast { tagFilter.matches(it.scenario.tags.toSet()) }
        val results = mutableListOf<ScenarioResult>()
        var chain = resolvedTestResult()
        if (streaming != null) {
            chain = chain.thenRun {
                streaming.onFeatureStart(feature)
                resolvedTestResult()
            }
        }
        var lastRule: Rule? = null
        planned.forEachIndexed { index, plan ->
            val rule = plan.rule
            if (rule != null && rule !== lastRule) {
                lastRule = rule
                chain = chain.thenRun {
                    streaming?.onRuleStart(rule)
                    resolvedTestResult()
                }
            }
            val screenshot = if (index == lastExecutedIndex) screenshotRequest else null
            chain = chain.thenRun {
                runScenario(plan.scenario, rule?.name, tagFilter, streaming, screenshot) { result ->
                    results += result
                }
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

    /**
     * Runs every scenario in [feature] that satisfies [tagFilter] inside a Compose UI test and
     * throws an [AssertionError] if any scenario is [ScenarioStatus.FAILED] or
     * [ScenarioStatus.UNDEFINED].
     *
     * Scenarios skipped by [tagFilter] do not fail the run, matching [FeatureResult.passed]. The
     * error message lists every failing scenario with its rule (if any), failing step and error
     * message.
     *
     * On wasmJs [runComposeUiTest] is asynchronous, so return the [TestResult] from the test
     * function. Do not wrap it in `runTest` or another function returning [TestResult]:
     * `kotlinx-coroutines-test` forbids nesting `TestResult`-returning functions.
     *
     * @param feature the parsed feature.
     * @param tagFilter the tag filter; defaults to [TagFilter.all].
     * @param reporter optional reporter that receives the scenario results.
     * @return a [TestResult] that completes when every scenario has finished.
     * @throws AssertionError when a scenario fails or is undefined.
     */
    public fun runOrThrow(
        feature: Feature,
        tagFilter: TagFilter = TagFilter.all,
        reporter: Reporter? = null,
    ): TestResult =
        run(feature, tagFilter, reporter) { results ->
            val failure = failureMessage(feature, results)
            if (failure != null) {
                val cause = results.firstOrNull { it.status == ScenarioStatus.FAILED }?.error
                throw AssertionError(failure, cause)
            }
        }

    private fun plan(feature: Feature): List<PlannedScenario> = buildList {
        val featureBackground = feature.background?.steps.orEmpty()
        feature.children.forEach { child ->
            when (child) {
                is Scenario -> {
                    add(
                        PlannedScenario(
                            scenario =
                                child.copy(
                                    steps = featureBackground + child.steps,
                                    tags = (feature.tags + child.tags).distinct(),
                                ),
                            rule = null,
                        ),
                    )
                }
                is ScenarioOutline -> {
                    child.expand(feature.tags, emptyList()).forEach { scenario ->
                        add(
                            PlannedScenario(
                                scenario =
                                    scenario.copy(steps = featureBackground + scenario.steps),
                                rule = null,
                            ),
                        )
                    }
                }
                is Rule -> {
                    val ruleBackground = featureBackground + child.background?.steps.orEmpty()
                    child.children.forEach { ruleChild ->
                        when (ruleChild) {
                            is Scenario -> {
                                add(
                                    PlannedScenario(
                                        scenario =
                                            ruleChild.copy(
                                                steps = ruleBackground + ruleChild.steps,
                                                tags =
                                                    (feature.tags + child.tags + ruleChild.tags)
                                                        .distinct(),
                                            ),
                                        rule = child,
                                    ),
                                )
                            }
                            is ScenarioOutline -> {
                                ruleChild.expand(feature.tags, child.tags).forEach { scenario ->
                                    add(
                                        PlannedScenario(
                                            scenario =
                                                scenario.copy(
                                                    steps = ruleBackground + scenario.steps,
                                                ),
                                            rule = child,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @OptIn(ExperimentalTestApi::class)
    private fun runScenario(
        scenario: Scenario,
        ruleName: String?,
        tagFilter: TagFilter,
        reporter: StreamingReporter?,
        screenshot: ScreenshotRequest?,
        onResult: (ScenarioResult) -> Unit,
    ): TestResult {
        reporter?.onScenarioStart(scenario)
        if (!tagFilter.matches(scenario.tags.toSet())) {
            val steps =
                scenario.steps.map { step ->
                    StepResult(
                        step.keyword,
                        step.text,
                        StepStatus.SKIPPED,
                        argument = step.argument,
                    )
                }
            steps.forEach { reporter?.onStepResult(it) }
            val result = ScenarioResult.fromSteps(scenario.name, steps, scenario.tags, ruleName)
            reporter?.onScenarioResult(result)
            onResult(result)
            return resolvedTestResult()
        }
        var result = ScenarioResult.fromSteps(scenario.name, emptyList(), scenario.tags, ruleName)
        return runComposeUiTest {
            val world = ComposeWorld()
            world.bind(this)
            try {
                result =
                    executeSteps(scenario, world) { step -> reporter?.onStepResult(step) }
                        .copy(ruleName = ruleName)
                if (screenshot != null) {
                    // Let finite animations such as button ripples settle before capturing.
                    mainClock.advanceTimeBy(1_000)
                    waitForIdle()
                    val png = captureScreenshotPng()
                    if (result.status == ScenarioStatus.PASSED) {
                        screenshot.verifier.verify(screenshot.featureName, png)
                    } else {
                        screenshot.verifier.recordFailure(screenshot.featureName, png)
                    }
                }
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
}

/**
 * Builds the failure message for [runOrThrow], or returns `null` when every scenario passed or was
 * skipped by a tag filter.
 */
internal fun failureMessage(feature: Feature, results: List<ScenarioResult>): String? {
    val failing = results.filter {
        it.status == ScenarioStatus.FAILED || it.status == ScenarioStatus.UNDEFINED
    }
    if (failing.isEmpty()) return null
    return buildString {
        append("Feature '")
        append(feature.name)
        append("' failed with ")
        append(failing.size)
        append(if (failing.size == 1) " failing scenario:" else " failing scenarios:")
        failing.forEach { result ->
            append("\n  - ")
            if (result.ruleName != null) {
                append("Rule '")
                append(result.ruleName)
                append("' / ")
            }
            append("Scenario '")
            append(result.name)
            append("' ")
            append(result.status)
            append(" at step '")
            append(result.failingStep ?: "<unknown>")
            append("'")
            when (result.status) {
                ScenarioStatus.FAILED -> {
                    val message = result.error?.message ?: result.error?.toString()
                    if (message != null) {
                        append(": ")
                        append(message)
                    }
                }
                ScenarioStatus.UNDEFINED -> append(": no step definition matched")
                else -> Unit
            }
        }
    }
}
