package org.audux.kornichon

import org.audux.kornichon.expressions.CompiledExpression
import org.audux.kornichon.expressions.ExpressionCompiler
import org.audux.kornichon.expressions.ParameterType
import org.audux.kornichon.expressions.gherkin.StepArgument

/**
 * A registered step definition: a compiled expression plus the glue that runs it.
 *
 * @param W the world type.
 * @property expression the original step expression text.
 * @property compiled the compiled expression used for matching, or `null` before
 *   [StepRegistry.freeze].
 * @property body the glue invoked with the world, the captured arguments and the step argument.
 */
public class StepDefinition<W : Any>
internal constructor(
    public val expression: String,
    public val compiled: CompiledExpression?,
    public val body: (W, List<Any?>, StepArgument?) -> Unit,
)

/**
 * A registry of step definitions and parameter types for a world of type [W].
 *
 * Parameter types are resolved when the registry is [freeze]d, after all glue has been registered,
 * so the order in which glue files are registered does not matter.
 *
 * @param W the world type shared by every step in this registry.
 */
public class StepRegistry<W : Any> {
    private val definitions = mutableListOf<StepDefinition<W>>()
    private val parameterTypes = mutableMapOf<String, ParameterType<*>>()
    private var frozen: Boolean = false

    /** Registers a parameter type under [name]. */
    public fun parameterType(name: String, regexp: String, transformer: (String) -> Any?) {
        check(!frozen) { "Cannot register parameter type '$name' after the registry is frozen" }
        parameterTypes[name] = ParameterType(name, regexp, transformer)
    }

    /** Registers a step definition for [expression]. */
    public fun add(expression: String, body: (W, List<Any?>, StepArgument?) -> Unit) {
        check(!frozen) { "Cannot register step '$expression' after the registry is frozen" }
        definitions += StepDefinition(expression, compiled = null, body = body)
    }

    /**
     * Compiles every registered expression against the registered parameter types.
     *
     * Call this once, after all glue has been registered. It is idempotent.
     */
    public fun freeze() {
        if (frozen) return
        val compiled = definitions.map { definition ->
            StepDefinition(
                expression = definition.expression,
                compiled = ExpressionCompiler.compile(definition.expression, parameterTypes),
                body = definition.body,
            )
        }
        definitions.clear()
        definitions += compiled
        frozen = true
    }

    /** All registered step definitions, in registration order. */
    public fun definitions(): List<StepDefinition<W>> = definitions.toList()

    /** All registered parameter types keyed by name. */
    public fun parameterTypes(): Map<String, ParameterType<*>> = parameterTypes.toMap()

    /**
     * Finds the first step definition whose expression matches [text].
     *
     * Matching is first-match-wins: definitions are checked in registration order and the first
     * match is returned. If two definitions can match the same text, the earlier one wins silently.
     * Use [findAll] to detect overlapping definitions.
     *
     * @return the definition and its captured arguments, or `null` if nothing matches.
     */
    public fun find(text: String): Pair<StepDefinition<W>, List<Any?>>? {
        check(frozen) { "Call freeze() before matching steps" }
        definitions.forEach { definition ->
            val compiled =
                definition.compiled
                    ?: error(
                        "Step '${definition.expression}' was not compiled; call freeze() first",
                    )
            val args = compiled.match(text)
            if (args != null) return definition to args
        }
        return null
    }

    /**
     * Finds every step definition whose expression matches [text], in registration order.
     *
     * A result with more than one entry means the step is ambiguous. The runtime's [find] uses the
     * first entry; callers that want to reject ambiguous steps can check the size of this list.
     *
     * @return the matching definitions and their captured arguments, or an empty list if nothing
     *   matches.
     */
    public fun findAll(text: String): List<Pair<StepDefinition<W>, List<Any?>>> {
        check(frozen) { "Call freeze() before matching steps" }
        val matches = mutableListOf<Pair<StepDefinition<W>, List<Any?>>>()
        definitions.forEach { definition ->
            val compiled =
                definition.compiled
                    ?: error(
                        "Step '${definition.expression}' was not compiled; call freeze() first",
                    )
            val args = compiled.match(text)
            if (args != null) matches += definition to args
        }
        return matches
    }
}
