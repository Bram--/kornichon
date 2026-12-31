package org.audux.kornichon

import org.audux.kornichon.expressions.gherkin.DataTable
import org.audux.kornichon.expressions.gherkin.DocString
import org.audux.kornichon.expressions.gherkin.Feature
import org.audux.kornichon.expressions.gherkin.Rule
import org.audux.kornichon.expressions.gherkin.Scenario
import org.audux.kornichon.expressions.gherkin.StepKeyword

private const val RESET = "\u001B[0m"
private const val BOLD = "\u001B[1m"
private const val GREEN = "\u001B[32m"
private const val RED = "\u001B[31m"
private const val YELLOW = "\u001B[33m"
private const val GRAY = "\u001B[90m"

/**
 * Prints a Cucumber-style report of a feature run to the console.
 *
 * The report lists the feature, its rules, scenarios and every step, coloured green for passed
 * steps and red for failed steps. Doc strings and data tables are printed under their step. Pass it
 * to [ScenarioRunner.run] or `ComposeScenarioRunner.run`:
 * ```kotlin
 * val feature = GherkinParser.parse(featureText)
 * val result = ScenarioRunner(steps) { World() }.run(feature, reporter = ConsoleReporter())
 * ```
 *
 * By default the report is written to the process's real standard output on the JVM and on Android
 * host tests, so it appears in the console even when Gradle captures `System.out`. On other targets
 * it uses `println`. Gradle still skips up-to-date test tasks; use `--rerun` to force a run.
 *
 * @param color when `true`, the report uses ANSI escape codes. Disable this for plain-text logs.
 * @param write receives each line of the report; defaults to the process's standard output.
 */
public class ConsoleReporter(
    private val color: Boolean = true,
    private val write: (String) -> Unit = defaultConsoleWriter(),
) : StreamingReporter {
    /**
     * Prints [result] for [feature].
     *
     * @param feature the parsed feature that was run.
     * @param result the feature result returned by [ScenarioRunner.run].
     */
    public fun report(feature: Feature, result: FeatureResult) {
        report(feature, result.scenarios)
    }

    /**
     * Prints [results] for [feature].
     *
     * @param feature the parsed feature that was run.
     * @param results the per-scenario results, in execution order.
     */
    public override fun report(feature: Feature, results: List<ScenarioResult>) {
        writeFeature(feature)
        var lastRule: String? = null
        results.forEach { result ->
            if (result.ruleName != lastRule) {
                lastRule = result.ruleName
                if (result.ruleName != null) {
                    write("")
                    write("  ${bold("Rule: ${result.ruleName}")}")
                }
            }
            write("")
            writeScenario(result)
        }
        write("")
        writeSummary(results)
    }

    /** Prints the feature header before the first scenario runs. */
    public override fun onFeatureStart(feature: Feature) {
        writeFeature(feature)
    }

    /** Prints the rule header before the first scenario of the rule runs. */
    public override fun onRuleStart(rule: Rule) {
        write("")
        write("  ${bold("Rule: ${rule.name}")}")
    }

    /** Prints the scenario header before its steps run. */
    public override fun onScenarioStart(scenario: Scenario) {
        write("")
        if (scenario.tags.isNotEmpty()) {
            write("  ${tags(scenario.tags)}")
        }
        write("  ${bold("Scenario: ${scenario.name}")}")
    }

    /** Prints a step as soon as it finishes. */
    public override fun onStepResult(step: StepResult) {
        writeStep(step)
    }

    /** Prints the summary after the last scenario finishes. */
    public override fun onFeatureFinish(feature: Feature, results: List<ScenarioResult>) {
        write("")
        writeSummary(results)
    }

    private fun writeFeature(feature: Feature) {
        if (feature.tags.isNotEmpty()) {
            write(tags(feature.tags))
        }
        write("${bold("Feature:")} ${feature.name}")
        if (feature.description.isNotBlank()) {
            feature.description.lines().forEach { line -> write("  $line") }
        }
    }

    private fun writeScenario(result: ScenarioResult) {
        if (result.tags.isNotEmpty()) {
            write("  ${tags(result.tags)}")
        }
        val statusColor =
            when (result.status) {
                ScenarioStatus.PASSED -> GREEN
                ScenarioStatus.FAILED -> RED
                ScenarioStatus.UNDEFINED -> YELLOW
                ScenarioStatus.SKIPPED -> GRAY
            }
        write("  ${colorize("Scenario: ${result.name}", statusColor + BOLD)}")
        result.steps.forEach { step -> writeStep(step) }
    }

    private fun writeStep(step: StepResult) {
        val (symbol, statusColor) =
            when (step.status) {
                StepStatus.PASSED -> "✔" to GREEN
                StepStatus.FAILED -> "✘" to RED
                StepStatus.UNDEFINED -> "?" to YELLOW
                StepStatus.SKIPPED -> "-" to GRAY
            }
        write(colorize("    $symbol ${step.keyword.label()} ${step.text}", statusColor))
        when (val argument = step.argument) {
            is DocString -> {
                val opening =
                    if (argument.mediaType != null) "\"\"\"${argument.mediaType}" else "\"\"\""
                write(colorize("      $opening", GRAY))
                argument.content.lines().forEach { line -> write(colorize("      $line", GRAY)) }
                write(colorize("      \"\"\"", GRAY))
            }
            is DataTable -> {
                argument.rows.forEach { row ->
                    write(colorize("      | ${row.joinToString(" | ")} |", GRAY))
                }
            }
            null -> Unit
        }
        if (step.status == StepStatus.FAILED && step.error != null) {
            val message = step.error.message ?: step.error.toString()
            message.lines().forEach { line -> write(colorize("      $line", RED)) }
        }
    }

    private fun writeSummary(results: List<ScenarioResult>) {
        val total = results.size
        val passed = results.count { it.status == ScenarioStatus.PASSED }
        val failed = results.count { it.status == ScenarioStatus.FAILED }
        val undefined = results.count { it.status == ScenarioStatus.UNDEFINED }
        val skipped = results.count { it.status == ScenarioStatus.SKIPPED }
        val parts = buildList {
            if (passed > 0) add("$passed passed")
            if (failed > 0) add("$failed failed")
            if (undefined > 0) add("$undefined undefined")
            if (skipped > 0) add("$skipped skipped")
        }
        val scenarioWord = if (total == 1) "scenario" else "scenarios"
        val counts = if (parts.isEmpty()) "" else " (${parts.joinToString(", ")})"
        val summaryColor = if (failed == 0 && undefined == 0) GREEN else RED
        write(colorize("$total $scenarioWord$counts", summaryColor))
    }

    private fun tags(tags: List<String>): String = tags.joinToString(" ") { "@$it" }

    private fun bold(text: String): String = colorize(text, BOLD)

    private fun colorize(text: String, code: String): String =
        if (color) "$code$text$RESET" else text

    private fun StepKeyword.label(): String =
        when (this) {
            StepKeyword.GIVEN -> "Given"
            StepKeyword.WHEN -> "When"
            StepKeyword.THEN -> "Then"
            StepKeyword.AND -> "And"
            StepKeyword.BUT -> "But"
            StepKeyword.STAR -> "*"
        }
}
