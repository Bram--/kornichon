package org.audux.kornichon.expressions

/**
 * Turns a scenario name into a stable, readable test name.
 *
 * The result is safe to use as a Kotlin test method name or a JUnit display name: it keeps letters,
 * digits and spaces, collapses whitespace, and replaces everything else with a single space. The
 * output is never blank.
 */
public object TestNameSanitiser {
    /**
     * Sanitises [name] into a test name.
     *
     * @param name the raw scenario or outline name.
     * @return a non-blank, whitespace-collapsed name.
     */
    public fun sanitise(name: String): String {
        val builder = StringBuilder(name.length)
        name.forEach { char ->
            if (char.isLetterOrDigit() || char == ' ') {
                builder.append(char)
            } else {
                builder.append(' ')
            }
        }
        val collapsed = builder.toString().split(' ').filter { it.isNotEmpty() }.joinToString(" ")
        return collapsed.ifBlank { "unnamed scenario" }
    }
}
