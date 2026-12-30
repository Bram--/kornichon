package org.audux.kornichon

import org.audux.kornichon.expressions.gherkin.DataTable
import org.audux.kornichon.expressions.gherkin.DocString
import org.audux.kornichon.expressions.gherkin.Scenario
import org.audux.kornichon.expressions.gherkin.ScenarioOutline
import org.audux.kornichon.expressions.gherkin.Step

/**
 * Expands every examples row of this outline into a concrete [Scenario].
 *
 * Placeholders are substituted in the outline name, step text, doc strings and data tables. The
 * expanded scenario name keeps the `[row values]` suffix so examples remain distinguishable.
 */
public fun ScenarioOutline.expand(
    featureTags: List<String> = emptyList(),
    ruleTags: List<String> = emptyList(),
): List<Scenario> = examples.flatMap { examplesBlock ->
    examplesBlock.rows.map { row ->
        val values = examplesBlock.headers.zip(row).toMap()
        val expandedSteps = this@expand.steps.map { step -> step.substitute(values) }
        val expandedName =
            substitutePlaceholders(this@expand.name, values) + " [" + row.joinToString(", ") + "]"
        val expandedTags =
            (featureTags + ruleTags + this@expand.tags + examplesBlock.tags).distinct()
        Scenario(
            name = expandedName,
            steps = expandedSteps,
            tags = expandedTags,
            line = this@expand.line,
            description = this@expand.description,
        )
    }
}

/** Returns a copy of this step with placeholders substituted in its text and argument. */
internal fun Step.substitute(values: Map<String, String>): Step =
    copy(
        text = substitutePlaceholders(text, values),
        argument =
            when (val current = argument) {
                is DocString ->
                    current.copy(content = substitutePlaceholders(current.content, values))
                is DataTable ->
                    current.copy(
                        rows =
                            current.rows.map { row ->
                                row.map { cell -> substitutePlaceholders(cell, values) }
                            },
                    )
                null -> null
            },
    )

/**
 * Replaces `<name>` tokens in [text] with the matching value from [values] in a single pass.
 *
 * Values are not re-scanned, so a value that itself contains `<other>` is inserted literally.
 */
internal fun substitutePlaceholders(text: String, values: Map<String, String>): String {
    if (values.isEmpty() || '<' !in text) return text
    val result = StringBuilder()
    var index = 0
    while (index < text.length) {
        val char = text[index]
        if (char == '<') {
            val end = text.indexOf('>', index + 1)
            if (end > index + 1) {
                val key = text.substring(index + 1, end)
                val value = values[key]
                if (value != null) {
                    result.append(value)
                    index = end + 1
                    continue
                }
            }
        }
        result.append(char)
        index += 1
    }
    return result.toString()
}
