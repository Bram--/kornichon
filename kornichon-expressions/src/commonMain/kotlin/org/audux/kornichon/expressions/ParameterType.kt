package org.audux.kornichon.expressions

/**
 * A named parameter type that can be referenced from a step expression as `{name}`.
 *
 * A parameter type pairs a [name] with a [regexp] used to match the captured text and a
 * [transformer] that converts the matched text into a value of type [T].
 *
 * @param T the type produced by [transformer].
 * @property name the name used inside `{...}` in a step expression.
 * @property regexp the regular expression used to match the captured text.
 * @property transformer converts the matched text into a value of type [T].
 */
public class ParameterType<T>(
    public val name: String,
    public val regexp: String,
    public val transformer: (String) -> T,
) {
    init {
        require(name.isNotBlank()) { "Parameter type name must not be blank" }
        require(regexp.isNotBlank()) { "Parameter type '$name' must have a non-blank regexp" }
    }

    override fun toString(): String = "ParameterType(name=$name, regexp=$regexp)"
}
