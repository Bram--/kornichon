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
)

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
     */
    public fun run(
        feature: Feature,
        tagFilter: TagFilter = TagFilter.all,
        dryRun: Boolean = false,
    ): FeatureResult {
        val results = mutableListOf<ScenarioResult>()
        feature.scenarios.forEach { scenario ->
            results += runScenario(scenario, tagFilter, dryRun)
        }
        feature.outlines.forEach { outline ->
            expandOutline(outline).forEach { scenario ->
                results += runScenario(scenario, tagFilter, dryRun)
            }
        }
        return FeatureResult(feature.name, results)
    }

    private fun runScenario(
        scenario: Scenario,
        tagFilter: TagFilter,
        dryRun: Boolean,
    ): ScenarioResult {
        if (!tagFilter.matches(scenario.tags.toSet())) {
            return ScenarioResult(scenario.name, ScenarioStatus.SKIPPED)
        }
        // A fresh world per scenario, passed to every step body.
        val world: W = worldFactory()
        scenario.steps.forEach { step ->
            val match =
                registry.find(step.text)
                    ?: return ScenarioResult(
                        scenario.name,
                        ScenarioStatus.UNDEFINED,
                        failingStep = step.text,
                    )
            if (dryRun) return@forEach
            try {
                match.first.body(world, match.second)
            } catch (error: Throwable) {
                return ScenarioResult(
                    scenario.name,
                    ScenarioStatus.FAILED,
                    failingStep = step.text,
                    error = error,
                )
            }
        }
        return ScenarioResult(scenario.name, ScenarioStatus.PASSED)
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
