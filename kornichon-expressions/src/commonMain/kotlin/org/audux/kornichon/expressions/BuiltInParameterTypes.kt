package org.audux.kornichon.expressions

/**
 * The generic parameter types that ship with Kornichon.
 *
 * These are intentionally domain-neutral. Domain-specific parameter types belong in user code (see
 * `samples/login`), never in this library.
 */
public object BuiltInParameterTypes {
    /** Matches a double-quoted or single-quoted string and yields the unquoted content. */
    public val string: ParameterType<String> =
        ParameterType(
            name = "string",
            regexp = """"([^"\\]*(\\.[^"\\]*)*)"|'([^'\\]*(\\.[^'\\]*)*)'""",
        ) { raw ->
            unquote(raw)
        }

    /** Matches an integer and yields it as an [Int]. */
    public val int: ParameterType<Int> =
        ParameterType(
            name = "int",
            regexp = """-?\d+""",
        ) { raw ->
            raw.toInt()
        }

    /** Matches a floating point number and yields it as a [Double]. */
    public val float: ParameterType<Double> =
        ParameterType(
            name = "float",
            regexp = """-?\d*\.?\d+""",
        ) { raw ->
            raw.toDouble()
        }

    /** Matches a single word (no whitespace) and yields it as a [String]. */
    public val word: ParameterType<String> =
        ParameterType(
            name = "word",
            regexp = """[^\s]+""",
        ) { raw ->
            raw
        }

    /** All built-in parameter types keyed by their name. */
    public val all: Map<String, ParameterType<*>> =
        listOf(string, int, float, word).associateBy { it.name }

    private fun unquote(raw: String): String {
        if (raw.length < 2) return raw
        val first = raw.first()
        val last = raw.last()
        if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
            return raw.substring(1, raw.length - 1)
        }
        return raw
    }
}
