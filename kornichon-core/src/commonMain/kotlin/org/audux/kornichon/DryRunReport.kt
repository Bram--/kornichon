package org.audux.kornichon

import org.audux.kornichon.expressions.SnippetGenerator
import org.audux.kornichon.expressions.gherkin.Feature
import org.audux.kornichon.expressions.gherkin.Rule
import org.audux.kornichon.expressions.gherkin.Scenario
import org.audux.kornichon.expressions.gherkin.ScenarioOutline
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
     * Background steps are included once per scenario, matching how they are executed. Scenario
     * outlines are expanded with their examples before matching.
     */
    public fun undefinedSteps(feature: Feature): List<Step> {
        val undefined = mutableListOf<Step>()
        val featureBackground = feature.background?.steps.orEmpty()
        feature.children.forEach { child ->
            when (child) {
                is Scenario -> collectUndefined(featureBackground + child.steps, undefined)
                is ScenarioOutline -> {
                    child.expand(feature.tags, emptyList()).forEach { scenario ->
                        collectUndefined(featureBackground + scenario.steps, undefined)
                    }
                }
                is Rule -> {
                    val ruleBackground = featureBackground + child.background?.steps.orEmpty()
                    child.children.forEach { ruleChild ->
                        when (ruleChild) {
                            is Scenario ->
                                collectUndefined(ruleBackground + ruleChild.steps, undefined)
                            is ScenarioOutline -> {
                                ruleChild.expand(feature.tags, child.tags).forEach { scenario ->
                                    collectUndefined(ruleBackground + scenario.steps, undefined)
                                }
                            }
                        }
                    }
                }
            }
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

    private fun collectUndefined(steps: List<Step>, undefined: MutableList<Step>) {
        steps.forEach { step ->
            if (registry.find(step.text) == null) undefined += step
        }
    }
}
