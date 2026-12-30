package org.audux.kornichon.compose

import org.audux.kornichon.StepContext
import org.audux.kornichon.StepRegistry
import org.audux.kornichon.StepsScope

/**
 * A DSL scope for registering Compose step definitions.
 *
 * Step bodies receive the active [ComposeWorld] as their receiver, so they can use
 * [ComposeWorld.composeTest] to drive the UI. The keyword helpers mirror the core [StepsScope] but
 * with a world receiver. Use the `*WithContext` variants when a step needs the doc string or data
 * table attached to it.
 */
public class ComposeStepsScope
internal constructor(
    private val registry: StepRegistry<ComposeWorld>,
) {
    /** Registers a `Given` step. */
    public fun Given(expression: String, body: ComposeWorld.() -> Unit) {
        registry.add(expression) { world, _, _ -> world.body() }
    }

    /** Registers a `Given` step with one argument. */
    public fun <A> Given(expression: String, body: ComposeWorld.(A) -> Unit) {
        registry.add(expression) { world, args, _ -> world.body(cast(args, 0)) }
    }

    /** Registers a `Given` step that receives the step's doc string or data table. */
    public fun GivenWithContext(expression: String, body: ComposeWorld.(StepContext) -> Unit) {
        registry.add(expression) { world, _, argument -> world.body(StepContext(argument)) }
    }

    /** Registers a `When` step. */
    public fun When(expression: String, body: ComposeWorld.() -> Unit) {
        registry.add(expression) { world, _, _ -> world.body() }
    }

    /** Registers a `When` step with one argument. */
    public fun <A> When(expression: String, body: ComposeWorld.(A) -> Unit) {
        registry.add(expression) { world, args, _ -> world.body(cast(args, 0)) }
    }

    /** Registers a `When` step that receives the step's doc string or data table. */
    public fun WhenWithContext(expression: String, body: ComposeWorld.(StepContext) -> Unit) {
        registry.add(expression) { world, _, argument -> world.body(StepContext(argument)) }
    }

    /** Registers a `Then` step. */
    public fun Then(expression: String, body: ComposeWorld.() -> Unit) {
        registry.add(expression) { world, _, _ -> world.body() }
    }

    /** Registers a `Then` step with one argument. */
    public fun <A> Then(expression: String, body: ComposeWorld.(A) -> Unit) {
        registry.add(expression) { world, args, _ -> world.body(cast(args, 0)) }
    }

    /** Registers a `Then` step that receives the step's doc string or data table. */
    public fun ThenWithContext(expression: String, body: ComposeWorld.(StepContext) -> Unit) {
        registry.add(expression) { world, _, argument -> world.body(StepContext(argument)) }
    }

    /** Registers an `And` step. */
    public fun And(expression: String, body: ComposeWorld.() -> Unit) {
        registry.add(expression) { world, _, _ -> world.body() }
    }

    /** Registers an `And` step with one argument. */
    public fun <A> And(expression: String, body: ComposeWorld.(A) -> Unit) {
        registry.add(expression) { world, args, _ -> world.body(cast(args, 0)) }
    }

    /** Registers an `And` step that receives the step's doc string or data table. */
    public fun AndWithContext(expression: String, body: ComposeWorld.(StepContext) -> Unit) {
        registry.add(expression) { world, _, argument -> world.body(StepContext(argument)) }
    }

    /** Registers a `But` step. */
    public fun But(expression: String, body: ComposeWorld.() -> Unit) {
        registry.add(expression) { world, _, _ -> world.body() }
    }

    /** Registers a `But` step with one argument. */
    public fun <A> But(expression: String, body: ComposeWorld.(A) -> Unit) {
        registry.add(expression) { world, args, _ -> world.body(cast(args, 0)) }
    }

    /** Registers a `But` step that receives the step's doc string or data table. */
    public fun ButWithContext(expression: String, body: ComposeWorld.(StepContext) -> Unit) {
        registry.add(expression) { world, _, argument -> world.body(StepContext(argument)) }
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
