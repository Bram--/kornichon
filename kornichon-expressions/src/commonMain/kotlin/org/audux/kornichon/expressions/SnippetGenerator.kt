package org.audux.kornichon.expressions

import org.audux.kornichon.expressions.gherkin.Step
import org.audux.kornichon.expressions.gherkin.StepKeyword

/**
 * Generates Kotlin step-definition snippets for undefined steps.
 *
 * The generated snippet uses the generic built-in parameter types only, so it never invents
 * domain-specific parameter types.
 */
public object SnippetGenerator {
    /**
     * Generates a `steps { ... }` snippet for the given undefined [steps].
     *
     * @param steps the undefined steps, in the order they were encountered.
     * @return a Kotlin snippet, or an empty string when [steps] is empty.
     */
    public fun generate(steps: List<Step>): String {
        if (steps.isEmpty()) return ""
        val builder = StringBuilder("steps {\n")
        steps.forEach { step ->
            val keyword =
                when (step.keyword) {
                    StepKeyword.GIVEN -> "Given"
                    StepKeyword.WHEN -> "When"
                    StepKeyword.THEN -> "Then"
                    StepKeyword.AND -> "And"
                    StepKeyword.BUT -> "But"
                    StepKeyword.STAR -> "*"
                }
            val (expression, parameters) = toExpression(step.text)
            val lambda =
                if (parameters.isEmpty()) {
                    "{ }"
                } else {
                    val args = parameters.joinToString(", ") { it }
                    "{ $args -> }"
                }
            builder
                .append("    ")
                .append(keyword)
                .append("(\"")
                .append(expression)
                .append("\") ")
                .append(lambda)
                .append('\n')
        }
        builder.append("}\n")
        return builder.toString()
    }

    private fun toExpression(text: String): Pair<String, List<String>> {
        val parameters = mutableListOf<String>()
        val builder = StringBuilder()
        val words = text.split(" ")
        words.forEachIndexed { index, word ->
            if (index > 0) builder.append(' ')
            when {
                word.toIntOrNull() != null -> {
                    builder.append("{int}")
                    parameters += "arg${parameters.size}: Int"
                }

                word.toDoubleOrNull() != null -> {
                    builder.append("{float}")
                    parameters += "arg${parameters.size}: Double"
                }

                word.startsWith("\"") && word.endsWith("\"") && word.length > 1 -> {
                    builder.append("{string}")
                    parameters += "arg${parameters.size}: String"
                }

                else -> builder.append(word)
            }
        }
        return builder.toString() to parameters
    }
}
