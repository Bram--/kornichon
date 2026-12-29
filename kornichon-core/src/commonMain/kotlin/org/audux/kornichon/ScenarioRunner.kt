package org.audux.kornichon

import org.audux.kornichon.expressions.gherkin.Feature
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
    /** The tags declared on the scenario. */
    val tags: List<String> = emptyList(),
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
         * @param tags the tags declared on the scenario.
         */
        public fun fromSteps(
            name: String,
            steps: List<StepResult>,
            tags: List<String> = emptyList(),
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
    /** `true` when every scenario passed. */
    public val passed: Boolean
        get() = scenarios.all { it.status == ScenarioStatus.PASSED }
}

/**
 * Runs Gherkin scenarios against a [StepRegistry].
 *
 * The runner is world-agnostic: the caller supplies a factory that creates a fresh world for each
 * scenario, and the registry's step bodies close over that world.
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
        feature.scenarios.forEach { scenario ->
            results += runScenario(scenario, tagFilter, dryRun, streaming)
        }
        feature.outlines.forEach { outline ->
            expandOutline(outline).forEach { scenario ->
                results += runScenario(scenario, tagFilter, dryRun, streaming)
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

    private fun runScenario(
        scenario: Scenario,
        tagFilter: TagFilter,
        dryRun: Boolean,
        reporter: StreamingReporter?,
    ): ScenarioResult {
        reporter?.onScenarioStart(scenario)
        val result =
            if (!tagFilter.matches(scenario.tags.toSet())) {
                val steps =
                    scenario.steps.map { StepResult(it.keyword, it.text, StepStatus.SKIPPED) }
                steps.forEach { reporter?.onStepResult(it) }
                ScenarioResult.fromSteps(scenario.name, steps, scenario.tags)
            } else {
                // A fresh world per scenario, passed to every step body.
                val world: W = worldFactory()
                executeScenario(scenario, registry, world, dryRun) { step ->
                    reporter?.onStepResult(step)
                }
            }
        reporter?.onScenarioResult(result)
        return result
    }

    private fun expandOutline(outline: ScenarioOutline): List<Scenario> =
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

    private fun substitute(text: String, values: Map<String, String>): String {
        var result = text
        values.forEach { (key, value) ->
            result = result.replace("<$key>", value)
        }
        return result
    }
}
