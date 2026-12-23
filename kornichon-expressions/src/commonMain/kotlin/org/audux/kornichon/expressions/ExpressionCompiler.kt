package org.audux.kornichon.expressions

/**
 * A compiled step expression: a regular expression plus the ordered parameter types that correspond
 * to its capture groups.
 *
 * @property source the original expression text, e.g. `I have {int} items`.
 * @property regexp the compiled regular expression, anchored with `^` and `$`.
 * @property parameterTypes the parameter types in capture-group order.
 */
public class CompiledExpression
internal constructor(
    public val source: String,
    public val regexp: String,
    public val parameterTypes: List<ParameterType<*>>,
) {
    private val pattern: Regex = Regex(regexp)

    /**
     * Attempts to match [text] against this expression.
     *
     * @return the captured arguments in parameter order, or `null` if [text] does not match.
     */
    public fun match(text: String): List<Any?>? {
        val result = pattern.matchEntire(text) ?: return null
        return parameterTypes.mapIndexed { index, type ->
            val raw = result.groupValues[index + 1]
            type.transformer(raw)
        }
    }

    override fun toString(): String = "CompiledExpression(source=$source, regexp=$regexp)"
}

/**
 * Compiles Cucumber-style step expressions into [CompiledExpression]s.
 *
 * Supported syntax:
 * - `{name}` references a parameter type by name.
 * - `{name:custom-regexp}` declares an inline parameter type with an explicit regexp.
 * - `(text)` marks an optional group.
 * - `(a/b)` marks an alternative group.
 * - `\/` escapes a literal slash.
 *
 * Parameter types are resolved from the supplied [parameterTypes] map, falling back to
 * [BuiltInParameterTypes]. Resolution happens at compile time, so registration order of the
 * parameter types does not matter.
 */
public object ExpressionCompiler {
    private const val PARAMETER_PATTERN = """\{([^}:]+)(?::([^}]+))?\}"""

    /**
     * Compiles [expression] using [parameterTypes] (merged over the built-in types).
     *
     * @throws ExpressionException if the expression is malformed or references an unknown parameter
     *   type.
     */
    public fun compile(
        expression: String,
        parameterTypes: Map<String, ParameterType<*>?> = emptyMap(),
    ): CompiledExpression {
        val resolved = BuiltInParameterTypes.all + parameterTypes
        val builder = StringBuilder("^")
        val usedTypes = mutableListOf<ParameterType<*>>()
        var index = 0

        while (index < expression.length) {
            val char = expression[index]
            when {
                char == '{' -> {
                    val end = expression.indexOf('}', index)
                    if (end < 0) {
                        throw ExpressionException("Unclosed parameter in expression: '$expression'")
                    }
                    val token = expression.substring(index, end + 1)
                    val match =
                        Regex(PARAMETER_PATTERN).matchEntire(token)
                            ?: throw ExpressionException(
                                "Malformed parameter '$token' in '$expression'",
                            )
                    val name = match.groupValues[1]
                    val inlineRegexp = match.groupValues[2]
                    val type =
                        if (inlineRegexp.isNotEmpty()) {
                            ParameterType(name, inlineRegexp) { it }
                        } else {
                            resolved[name]
                                ?: throw ExpressionException(
                                    "Unknown parameter type '{$name}' in expression '$expression'. " +
                                        "Register it before compiling, or use {name:regexp}.",
                                )
                        }
                    builder.append('(').append(type.regexp).append(')')
                    usedTypes += type
                    index = end + 1
                }

                char == '(' -> {
                    val end = findGroupEnd(expression, index)
                    if (end < 0) {
                        throw ExpressionException("Unclosed group in expression: '$expression'")
                    }
                    val inner = expression.substring(index + 1, end)
                    builder.append("(?:").append(compileGroup(inner)).append(')')
                    index = end + 1
                }

                char == '\\' && index + 1 < expression.length -> {
                    builder.append(Regex.escape(expression[index + 1].toString()))
                    index += 2
                }

                else -> {
                    builder.append(Regex.escape(char.toString()))
                    index += 1
                }
            }
        }

        builder.append('$')
        return CompiledExpression(expression, builder.toString(), usedTypes)
    }

    private fun compileGroup(inner: String): String {
        val alternatives = splitAlternatives(inner)
        // A single alternative, e.g. `(s)`, is an optional group. Multiple alternatives,
        // e.g. `(a/b)`, are an alternation.
        return if (alternatives.size == 1) {
            Regex.escape(alternatives.single()) + "?"
        } else {
            alternatives.joinToString("|") { Regex.escape(it) }
        }
    }

    private fun splitAlternatives(inner: String): List<String> {
        val parts = mutableListOf<String>()
        val current = StringBuilder()
        var index = 0
        while (index < inner.length) {
            val char = inner[index]
            if (char == '\\' && index + 1 < inner.length) {
                current.append(inner[index + 1])
                index += 2
            } else if (char == '/') {
                parts += current.toString()
                current.clear()
                index += 1
            } else {
                current.append(char)
                index += 1
            }
        }
        parts += current.toString()
        return parts
    }

    private fun findGroupEnd(expression: String, start: Int): Int {
        var depth = 0
        var index = start
        while (index < expression.length) {
            when (expression[index]) {
                '\\' -> index += 1
                '(' -> depth += 1
                ')' -> {
                    depth -= 1
                    if (depth == 0) return index
                }
            }
            index += 1
        }
        return -1
    }
}
