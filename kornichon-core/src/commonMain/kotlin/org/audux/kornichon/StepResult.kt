package org.audux.kornichon

import org.audux.kornichon.expressions.gherkin.StepArgument
import org.audux.kornichon.expressions.gherkin.StepKeyword

/** The outcome of running a single step. */
public enum class StepStatus {
    /** The step matched a definition and ran without throwing. */
    PASSED,

    /** The step threw an exception. */
    FAILED,

    /** The step had no matching definition. */
    UNDEFINED,

    /** The step was not run because an earlier step failed or the scenario was skipped. */
    SKIPPED,
}

/** The result of running one step. */
public data class StepResult(
    /** The keyword that introduced the step. */
    val keyword: StepKeyword,
    /** The step text, without the keyword. */
    val text: String,
    /** The outcome. */
    val status: StepStatus,
    /** The error thrown by a failing step, if any. */
    val error: Throwable? = null,
    /** The doc string or data table attached to the step, if any. */
    val argument: StepArgument? = null,
)
