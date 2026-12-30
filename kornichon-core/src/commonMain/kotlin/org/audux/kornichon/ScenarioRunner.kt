package org.audux.kornichon

import org.audux.kornichon.expressions.gherkin.Feature
import org.audux.kornichon.expressions.gherkin.Rule
import org.audux.kornichon.expressions.gherkin.Scenario
import org.audux.kornichon.expressions.gherkin.ScenarioOutline
import org.audux.kornichon.expressions.gherkin.Step

/** The outcome of running a single scenario. */
public enum class ScenarioStatus {
    /** Every step matched a definition and ran without throwing. */
    PASSED,

    /** A step threw an exception. */
    FAILED,

    /** A step had no matching definition. */
    UNDEFINED,

    /** The scenario was skipped because of tag filtering. */
    SKIPPED,
}

/** The result of running one scenario. */
public data class ScenarioResult(
    /** The scenario name. */
    val name: String,
    /** The outcome. */
    val status: ScenarioStatus,
    /** The step that failed or was undefined, if any. */
    val failingStep: String? = null,
    /** The error thrown by a failing step, if any. */
    val error: Throwable? = null,
    /** The per-step results, in execution order. */
    val steps: List<StepResult> = emptyList(),
    /** The effective tags of the scenario, including inherited feature, rule and examples tags. */
    val tags: List<String> = emptyList(),
    /** The name of the rule that contains the scenario, if any. */
    val ruleName: String? = null,
) {
    /** Factories for [ScenarioResult]. */
    public companion object {
        /**
         * Builds a [ScenarioResult] from per-step results.
         *
         * The scenario status is derived from the first step that did not pass: a
         * [StepStatus.FAILED] step makes the scenario [ScenarioStatus.FAILED], a
         * [StepStatus.UNDEFINED] step makes it [ScenarioStatus.UNDEFINED], and a scenario whose
         * steps are all [StepStatus.SKIPPED] is [ScenarioStatus.SKIPPED]. Otherwise the scenario is
         * [ScenarioStatus.PASSED].
         *
         * @param name the scenario name.
         * @param steps the per-step results, in execution order.
         * @param tags the effective tags of the scenario.
         * @param ruleName the name of the rule that contains the scenario, if any.
         */
        public fun fromSteps(
            name: String,
            steps: List<StepResult>,
            tags: List<String> = emptyList(),
            ruleName: String? = null,
        ): ScenarioResult {
            val failed = steps.firstOrNull { it.status == StepStatus.FAILED }
            val undefined = steps.firstOrNull { it.status == StepStatus.UNDEFINED }
            val status =
                when {
                    failed != null -> ScenarioStatus.FAILED
                    undefined != null -> ScenarioStatus.UNDEFINED
                    steps.isNotEmpty() && steps.all { it.status == StepStatus.SKIPPED } ->
                        ScenarioStatus.SKIPPED
                    else -> ScenarioStatus.PASSED
                }
            val failing = failed ?: undefined
            return ScenarioResult(
                name = name,
                status = status,
                failingStep = failing?.text,
                error = failed?.error,
                steps = steps,
                tags = tags,
                ruleName = ruleName,
            )
        }
    }
}

/** The result of running a whole feature. */
public data class FeatureResult(
    /** The feature name. */
    val feature: String,
    /** The per-scenario results. */
    val scenarios: List<ScenarioResult>,
) {
    /**
     * `true` when no scenario failed or was undefined.
     *
     * Scenarios skipped by a [TagFilter] do not make the run fail, so a filtered run that executes
     * only passing scenarios reports `passed = true`.
     */
    public val passed: Boolean
        get() = scenarios.none {
            it.status == ScenarioStatus.FAILED || it.status == ScenarioStatus.UNDEFINED
        }
}

/**
 * Runs Gherkin scenarios against a [StepRegistry].
 *
 * The runner is world-agnostic: the caller supplies a factory that creates a fresh world for each
 * scenario, and the registry's step bodies close over that world.
 *
 * Scenarios, outlines and rules run in declaration order. Feature and rule background steps are
 * prepended to each scenario, and tags are inherited from the feature, rule, outline and examples
 * block.
 *
 * @param W the world type.
 */
public class ScenarioRunner<W : Any>(
    private val registry: StepRegistry<W>,
    private val worldFactory: () -> W,
) {
    init {
        registry.freeze()
    }

    /**
     * Runs every scenario in [feature] that satisfies [tagFilter].
     *
     * @param feature the parsed feature.
     * @param tagFilter the tag filter; defaults to [TagFilter.all].
     * @param dryRun when `true`, steps are matched but not executed.
     * @param reporter optional reporter that receives the scenario results. A [StreamingReporter]
     *   receives events as each scenario and step finishes; other reporters receive the results
     *   once the run finishes.
     */
    public fun run(
        feature: Feature,
        tagFilter: TagFilter = TagFilter.all,
        dryRun: Boolean = false,
        reporter: Reporter? = null,
    ): FeatureResult {
        val streaming = reporter as? StreamingReporter
        streaming?.onFeatureStart(feature)
        val results = mutableListOf<ScenarioResult>()
        val featureBackground = feature.background?.steps.orEmpty()
        feature.children.forEach { child ->
            when (child) {
                is Scenario -> {
                    results +=
                        runScenario(
                            scenario = child,
                            effectiveTags = (feature.tags + child.tags).distinct(),
                            backgroundSteps = featureBackground,
                            ruleName = null,
                            tagFilter = tagFilter,
                            dryRun = dryRun,
                            reporter = streaming,
                        )
                }
                is ScenarioOutline -> {
                    results +=
                        runOutline(
                            outline = child,
                            featureTags = feature.tags,
                            ruleTags = emptyList(),
                            backgroundSteps = featureBackground,
                            ruleName = null,
                            tagFilter = tagFilter,
                            dryRun = dryRun,
                            reporter = streaming,
                        )
                }
                is Rule -> {
                    streaming?.onRuleStart(child)
                    val ruleBackground = featureBackground + child.background?.steps.orEmpty()
                    child.children.forEach { ruleChild ->
                        when (ruleChild) {
                            is Scenario -> {
                                results +=
                                    runScenario(
                                        scenario = ruleChild,
                                        effectiveTags =
                                            (feature.tags + child.tags + ruleChild.tags).distinct(),
                                        backgroundSteps = ruleBackground,
                                        ruleName = child.name,
                                        tagFilter = tagFilter,
                                        dryRun = dryRun,
                                        reporter = streaming,
                                    )
                            }
                            is ScenarioOutline -> {
                                results +=
                                    runOutline(
                                        outline = ruleChild,
                                        featureTags = feature.tags,
                                        ruleTags = child.tags,
                                        backgroundSteps = ruleBackground,
                                        ruleName = child.name,
                                        tagFilter = tagFilter,
                                        dryRun = dryRun,
                                        reporter = streaming,
                                    )
                            }
                        }
                    }
                }
            }
        }
        val result = FeatureResult(feature.name, results)
        if (streaming != null) {
            streaming.onFeatureFinish(feature, result.scenarios)
        } else {
            reporter?.report(feature, result.scenarios)
        }
        return result
    }

    private fun runOutline(
        outline: ScenarioOutline,
        featureTags: List<String>,
        ruleTags: List<String>,
        backgroundSteps: List<Step>,
        ruleName: String?,
        tagFilter: TagFilter,
        dryRun: Boolean,
        reporter: StreamingReporter?,
    ): List<ScenarioResult> =
        outline.expand(featureTags, ruleTags).map { scenario ->
            runScenario(
                scenario = scenario,
                effectiveTags = scenario.tags,
                backgroundSteps = backgroundSteps,
                ruleName = ruleName,
                tagFilter = tagFilter,
                dryRun = dryRun,
                reporter = reporter,
            )
        }

    private fun runScenario(
        scenario: Scenario,
        effectiveTags: List<String>,
        backgroundSteps: List<Step>,
        ruleName: String?,
        tagFilter: TagFilter,
        dryRun: Boolean,
        reporter: StreamingReporter?,
    ): ScenarioResult {
        val effectiveScenario =
            scenario.copy(
                steps = backgroundSteps + scenario.steps,
                tags = effectiveTags,
            )
        reporter?.onScenarioStart(effectiveScenario)
        val result =
            if (!tagFilter.matches(effectiveScenario.tags.toSet())) {
                val steps =
                    effectiveScenario.steps.map { step ->
                        StepResult(
                            step.keyword,
                            step.text,
                            StepStatus.SKIPPED,
                            argument = step.argument,
                        )
                    }
                steps.forEach { reporter?.onStepResult(it) }
                ScenarioResult.fromSteps(
                    effectiveScenario.name,
                    steps,
                    effectiveScenario.tags,
                    ruleName,
                )
            } else {
                // A fresh world per scenario, passed to every step body.
                val world: W = worldFactory()
                executeScenario(effectiveScenario, registry, world, dryRun) { step ->
                        reporter?.onStepResult(step)
                    }
                    .copy(ruleName = ruleName)
            }
        reporter?.onScenarioResult(result)
        return result
    }
}
