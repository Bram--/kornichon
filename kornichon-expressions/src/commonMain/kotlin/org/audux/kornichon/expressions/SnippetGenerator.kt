package org.audux.kornichon.expressions

import org.audux.kornichon.expressions.gherkin.Step
import org.audux.kornichon.expressions.gherkin.StepKeyword

/**
 * Generates Kotlin step-definition snippets for undefined steps.
 *
 * The generated snippet uses the generic built-in parameter types only, so it never invents
 * domain-specific parameter types. Quoted strings (including strings containing spaces) become
 * `{string}`, integer and decimal tokens become `{int}` and `{float}`, and literal Cucumber
 * expression metacharacters are escaped so the generated expression matches the original step text.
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
                .append(expression.toKotlinStringLiteral())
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
        var index = 0
        while (index < text.length) {
            val char = text[index]
            when {
                char == '"' || char == '\'' -> {
                    val end = findClosingQuote(text, index, char)
                    if (end > index) {
                        builder.append("{string}")
                        parameters += "arg${parameters.size}: String"
                        index = end + 1
                    } else {
                        builder.append(char)
                        index += 1
                    }
                }

                isNumberStart(text, index) && isTokenStart(text, index) -> {
                    val end = findNumberEnd(text, index)
                    if (isTokenEnd(text, end)) {
                        val token = text.substring(index, end)
                        when {
                            token.toIntOrNull() != null -> {
                                builder.append("{int}")
                                parameters += "arg${parameters.size}: Int"
                            }

                            token.toDoubleOrNull() != null -> {
                                builder.append("{float}")
                                parameters += "arg${parameters.size}: Double"
                            }

                            else -> builder.append(token)
                        }
                        index = end
                    } else {
                        builder.append(char)
                        index += 1
                    }
                }

                else -> {
                    builder.append(escapeExpressionChar(char))
                    index += 1
                }
            }
        }
        return builder.toString() to parameters
    }

    private fun findClosingQuote(text: String, start: Int, quote: Char): Int {
        var index = start + 1
        while (index < text.length) {
            val char = text[index]
            if (char == '\\' && index + 1 < text.length) {
                index += 2
                continue
            }
            if (char == quote) return index
            index += 1
        }
        return -1
    }

    private fun isNumberStart(text: String, index: Int): Boolean {
        val char = text[index]
        if (char.isDigit()) return true
        return char == '-' && text.getOrNull(index + 1)?.isDigit() == true
    }

    private fun findNumberEnd(text: String, start: Int): Int {
        var index = start
        if (text[index] == '-') index += 1
        while (index < text.length && (text[index].isDigit() || text[index] == '.')) {
            index += 1
        }
        return index
    }

    private fun isTokenStart(text: String, index: Int): Boolean =
        index == 0 || text[index - 1].isWhitespace()

    private fun isTokenEnd(text: String, index: Int): Boolean =
        index == text.length || text[index].isWhitespace()

    private fun escapeExpressionChar(char: Char): String =
        when (char) {
            '\\',
            '{',
            '}',
            '(',
            ')' -> "\\$char"

            else -> char.toString()
        }

    private fun String.toKotlinStringLiteral(): String = buildString {
        for (char in this@toKotlinStringLiteral) {
            when (char) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '$' -> append("\\$")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(char)
            }
        }
    }
}
