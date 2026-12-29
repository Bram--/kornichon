package org.audux.kornichon

import org.audux.kornichon.expressions.gherkin.Scenario

/**
 * Runs [scenario]'s steps against [registry] using [world] and records a [StepResult] for every
 * step.
 *
 * Steps after the first failure or undefined step are recorded as [StepStatus.SKIPPED]. When
 * [dryRun] is `true`, steps are matched but not executed.
 *
 * @param W the world type.
 * @param scenario the scenario to run.
 * @param registry the frozen step registry.
 * @param world the world passed to every step body.
 * @param dryRun when `true`, steps are matched but not executed.
 * @param onStep called with each step result as soon as the step finishes.
 * @return the scenario result, including per-step results.
 */
public fun <W : Any> executeScenario(
    scenario: Scenario,
    registry: StepRegistry<W>,
    world: W,
    dryRun: Boolean = false,
    onStep: (StepResult) -> Unit = {},
): ScenarioResult {
    val steps = mutableListOf<StepResult>()
    var stopped = false
    scenario.steps.forEach { step ->
        val result =
            if (stopped) {
                StepResult(step.keyword, step.text, StepStatus.SKIPPED)
            } else {
                val match = registry.find(step.text)
                when {
                    match == null -> {
                        stopped = true
                        StepResult(step.keyword, step.text, StepStatus.UNDEFINED)
                    }
                    dryRun -> StepResult(step.keyword, step.text, StepStatus.PASSED)
                    else -> {
                        try {
                            match.first.body(world, match.second)
                            StepResult(step.keyword, step.text, StepStatus.PASSED)
                        } catch (error: Throwable) {
                            stopped = true
                            StepResult(step.keyword, step.text, StepStatus.FAILED, error)
                        }
                    }
                }
            }
        steps += result
        onStep(result)
    }
    return ScenarioResult.fromSteps(scenario.name, steps, scenario.tags)
}
