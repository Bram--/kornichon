package org.audux.kornichon

import org.audux.kornichon.expressions.SnippetGenerator
import org.audux.kornichon.expressions.gherkin.Feature
import org.audux.kornichon.expressions.gherkin.Step

/**
 * Reports the steps of a [Feature] that have no matching definition.
 *
 * This is the "dry run" mode: it never executes glue, so it is safe to run against a feature to
 * discover which step definitions are still missing.
 */
public class DryRunReporter<W : Any>(
    private val registry: StepRegistry<W>,
) {
    init {
        registry.freeze()
    }

    /**
     * Returns the undefined steps of [feature], in declaration order.
     *
     * Background steps are included once per scenario, matching how they are executed.
     */
    public fun undefinedSteps(feature: Feature): List<Step> {
        val undefined = mutableListOf<Step>()
        val allSteps = buildList {
            addAll(feature.background)
            feature.scenarios.forEach { addAll(it.steps) }
            feature.outlines.forEach { addAll(it.steps) }
        }
        allSteps.forEach { step ->
            if (registry.find(step.text) == null) undefined += step
        }
        return undefined
    }

    /**
     * Returns a Kotlin `steps { ... }` snippet for the undefined steps of [feature].
     *
     * @return the snippet, or an empty string when every step is defined.
     */
    public fun snippet(feature: Feature): String =
        SnippetGenerator.generate(undefinedSteps(feature))
}
