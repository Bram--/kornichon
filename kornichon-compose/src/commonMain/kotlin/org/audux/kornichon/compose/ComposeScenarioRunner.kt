package org.audux.kornichon.compose

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import org.audux.kornichon.ScenarioResult
import org.audux.kornichon.ScenarioStatus
import org.audux.kornichon.StepRegistry
import org.audux.kornichon.TagFilter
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
     * @param feature the parsed feature.
     * @param tagFilter the tag filter; defaults to [TagFilter.all].
     * @return the per-scenario results.
     */
    @OptIn(ExperimentalTestApi::class)
    public fun run(
        feature: Feature,
        tagFilter: TagFilter = TagFilter.all,
    ): List<ScenarioResult> {
        registry.freeze()
        val results = mutableListOf<ScenarioResult>()
        feature.scenarios.forEach { scenario ->
            results += runScenario(scenario, tagFilter)
        }
        feature.outlines.forEach { outline ->
            expandOutline(outline).forEach { scenario ->
                results += runScenario(scenario, tagFilter)
            }
        }
        return results
    }

    @OptIn(ExperimentalTestApi::class)
    private fun runScenario(scenario: Scenario, tagFilter: TagFilter): ScenarioResult {
        if (!tagFilter.matches(scenario.tags.toSet())) {
            return ScenarioResult(scenario.name, ScenarioStatus.SKIPPED)
        }
        var result = ScenarioResult(scenario.name, ScenarioStatus.PASSED)
        runComposeUiTest {
            val world = ComposeWorld()
            world.bind(this)
            try {
                scenario.steps.forEach { step ->
                    val match = registry.find(step.text)
                    if (match == null) {
                        result =
                            ScenarioResult(
                                scenario.name,
                                ScenarioStatus.UNDEFINED,
                                failingStep = step.text,
                            )
                        return@forEach
                    }
                    try {
                        match.first.body(world, match.second)
                    } catch (error: Throwable) {
                        result =
                            ScenarioResult(
                                scenario.name,
                                ScenarioStatus.FAILED,
                                failingStep = step.text,
                                error = error,
                            )
                        return@forEach
                    }
                }
            } finally {
                world.unbind()
            }
        }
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
