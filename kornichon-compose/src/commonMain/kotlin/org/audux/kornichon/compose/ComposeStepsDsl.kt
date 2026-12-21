package org.audux.kornichon.compose

import org.audux.kornichon.StepRegistry
import org.audux.kornichon.StepsScope

/**
 * A DSL scope for registering Compose step definitions.
 *
 * Step bodies receive the active [ComposeWorld] as their receiver, so they can use
 * [ComposeWorld.composeTest] to drive the UI. The keyword helpers mirror the core
 * [StepsScope] but with a world receiver.
 */
public class ComposeStepsScope internal constructor(
    internal val registry: StepRegistry<ComposeWorld>,
) {
    /** Registers a `Given` step. */
    public fun Given(expression: String, body: ComposeWorld.() -> Unit) {
        registry.add(expression) { world, _ -> world.body() }
    }

    /** Registers a `Given` step with one argument. */
    public fun <A> Given(expression: String, body: ComposeWorld.(A) -> Unit) {
        registry.add(expression) { world, args -> world.body(cast(args, 0)) }
    }

    /** Registers a `When` step. */
    public fun When(expression: String, body: ComposeWorld.() -> Unit) {
        registry.add(expression) { world, _ -> world.body() }
    }

    /** Registers a `When` step with one argument. */
    public fun <A> When(expression: String, body: ComposeWorld.(A) -> Unit) {
        registry.add(expression) { world, args -> world.body(cast(args, 0)) }
    }

    /** Registers a `Then` step. */
    public fun Then(expression: String, body: ComposeWorld.() -> Unit) {
        registry.add(expression) { world, _ -> world.body() }
    }

    /** Registers a `Then` step with one argument. */
    public fun <A> Then(expression: String, body: ComposeWorld.(A) -> Unit) {
        registry.add(expression) { world, args -> world.body(cast(args, 0)) }
    }

    /** Registers an `And` step. */
    public fun And(expression: String, body: ComposeWorld.() -> Unit) {
        registry.add(expression) { world, _ -> world.body() }
    }

    /** Registers an `And` step with one argument. */
    public fun <A> And(expression: String, body: ComposeWorld.(A) -> Unit) {
        registry.add(expression) { world, args -> world.body(cast(args, 0)) }
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> cast(args: List<Any?>, index: Int): T = args[index] as T

    /** Registers a parameter type usable from `{name}` in this scope. */
    public fun parameterType(name: String, regexp: String, transformer: (String) -> Any?) {
        registry.parameterType(name, regexp, transformer)
    }
}

/**
 * Creates a [StepRegistry] of [ComposeWorld] and registers steps with the [ComposeStepsScope] DSL.
 *
 * ```kotlin
 * val steps = composeSteps {
 *     Given("the greeting is shown") {
 *         composeTest.setContent { Text("Hello", Modifier.testTag("greeting")) }
 *     }
 * }
 * ```
 */
public fun composeSteps(block: ComposeStepsScope.() -> Unit): StepRegistry<ComposeWorld> {
    val registry = StepRegistry<ComposeWorld>()
    ComposeStepsScope(registry).block()
    return registry
}
