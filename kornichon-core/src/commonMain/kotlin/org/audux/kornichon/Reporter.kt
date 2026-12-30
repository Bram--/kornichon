package org.audux.kornichon

import org.audux.kornichon.expressions.gherkin.Feature
import org.audux.kornichon.expressions.gherkin.Rule
import org.audux.kornichon.expressions.gherkin.Scenario

/**
 * Receives the results of a feature run.
 *
 * Pass an implementation to [ScenarioRunner.run] or `ComposeScenarioRunner.run` to report the
 * outcome of every scenario. [ConsoleReporter] is the built-in Cucumber-style console
 * implementation.
 */
public fun interface Reporter {
    /**
     * Reports [results] for [feature].
     *
     * @param feature the parsed feature that was run.
     * @param results the per-scenario results, in execution order.
     */
    public fun report(feature: Feature, results: List<ScenarioResult>)
}

/**
 * A [Reporter] that receives events while a feature is running.
 *
 * The runners call these methods as each scenario and step finishes, so implementations can print
 * progress while the tests are still running. [ConsoleReporter] implements this interface.
 */
public interface StreamingReporter : Reporter {
    /**
     * Called once before the first scenario runs.
     *
     * @param feature the parsed feature that is about to run.
     */
    public fun onFeatureStart(feature: Feature) {}

    /**
     * Called before the first scenario of a rule runs.
     *
     * @param rule the rule that is about to run.
     */
    public fun onRuleStart(rule: Rule) {}

    /**
     * Called before a scenario's steps run.
     *
     * @param scenario the scenario that is about to run.
     */
    public fun onScenarioStart(scenario: Scenario) {}

    /**
     * Called after each step finishes.
     *
     * @param step the result of the step that just finished.
     */
    public fun onStepResult(step: StepResult) {}

    /**
     * Called after a scenario finishes.
     *
     * @param result the result of the scenario that just finished.
     */
    public fun onScenarioResult(result: ScenarioResult) {}

    /**
     * Called once after the last scenario finishes.
     *
     * @param feature the parsed feature that was run.
     * @param results the per-scenario results, in execution order.
     */
    public fun onFeatureFinish(feature: Feature, results: List<ScenarioResult>) {}
}
