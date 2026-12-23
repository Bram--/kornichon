package org.audux.kornichon

/**
 * A tag filter expression, e.g. `@smoke and not @slow`.
 *
 * Supported operators: `and`, `or`, `not`, and parentheses. A bare tag matches when the scenario
 * carries that tag.
 */
public class TagFilter
internal constructor(
    private val predicate: (Set<String>) -> Boolean,
) {
    /** Returns `true` when [tags] satisfy this filter. */
    public fun matches(tags: Set<String>): Boolean = predicate(tags)

    public companion object {
        /** A filter that matches everything. */
        public val all: TagFilter = TagFilter { true }

        /**
         * Parses [expression] into a [TagFilter].
         *
         * @throws TagFilterException if the expression is malformed.
         */
        public fun parse(expression: String): TagFilter {
            val tokens = tokenize(expression)
            val parser = Parser(tokens)
            val predicate = parser.parseExpression()
            parser.expectEnd()
            return TagFilter(predicate)
        }

        private fun tokenize(expression: String): List<String> {
            val tokens = mutableListOf<String>()
            val current = StringBuilder()
            expression.forEach { char ->
                when {
                    char == '(' || char == ')' -> {
                        if (current.isNotEmpty()) {
                            tokens += current.toString()
                            current.clear()
                        }
                        tokens += char.toString()
                    }

                    char.isWhitespace() -> {
                        if (current.isNotEmpty()) {
                            tokens += current.toString()
                            current.clear()
                        }
                    }

                    else -> current.append(char)
                }
            }
            if (current.isNotEmpty()) tokens += current.toString()
            return tokens
        }

        private class Parser(private val tokens: List<String>) {
            private var index = 0

            fun parseExpression(): (Set<String>) -> Boolean = parseOr()

            private fun parseOr(): (Set<String>) -> Boolean {
                var left = parseAnd()
                while (peek() == "or") {
                    index += 1
                    val right = parseAnd()
                    val previous = left
                    left = { tags -> previous(tags) || right(tags) }
                }
                return left
            }

            private fun parseAnd(): (Set<String>) -> Boolean {
                var left = parseUnary()
                while (peek() == "and") {
                    index += 1
                    val right = parseUnary()
                    val previous = left
                    left = { tags -> previous(tags) && right(tags) }
                }
                return left
            }

            private fun parseUnary(): (Set<String>) -> Boolean {
                if (peek() == "not") {
                    index += 1
                    val inner = parseUnary()
                    return { tags -> !inner(tags) }
                }
                return parsePrimary()
            }

            private fun parsePrimary(): (Set<String>) -> Boolean {
                val token = peek() ?: throw TagFilterException("Unexpected end of tag filter")
                if (token == "(") {
                    index += 1
                    val inner = parseExpression()
                    if (peek() != ")") throw TagFilterException("Missing ')' in tag filter")
                    index += 1
                    return inner
                }
                index += 1
                val tag = token.removePrefix("@")
                return { tags -> tag in tags }
            }

            fun expectEnd() {
                if (index != tokens.size) {
                    throw TagFilterException("Unexpected token '${tokens[index]}' in tag filter")
                }
            }

            private fun peek(): String? = tokens.getOrNull(index)
        }
    }
}

/** Thrown when a tag filter expression cannot be parsed. */
public class TagFilterException(message: String) : IllegalArgumentException(message)
