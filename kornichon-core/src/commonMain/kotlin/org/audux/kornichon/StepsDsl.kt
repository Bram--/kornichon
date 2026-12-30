package org.audux.kornichon

import org.audux.kornichon.expressions.gherkin.StepArgument

/**
 * The context passed to a step body registered with [StepsScope.GivenWithContext] and friends.
 *
 * @property argument the doc string or data table attached to the step, if any.
 */
public class StepContext(
    /** The doc string or data table attached to the step, if any. */
    public val argument: StepArgument?,
)

/**
 * A DSL scope for registering step definitions.
 *
 * Step expressions must be plain string literals at the call site so a future IDE plugin can index
 * them statically. The [Given], [When], [Then], [And] and [But] helpers all register into the same
 * [StepRegistry]; the keyword is documentation only and does not affect matching.
 *
 * Step bodies receive the world as their receiver, so they can read and mutate it. Use the
 * `*WithContext` variants when a step needs the doc string or data table attached to it in the
 * feature file.
 *
 * @param W the world type shared by every step in this scope.
 */
public class StepsScope<W : Any>
internal constructor(
    internal val registry: StepRegistry<W>,
) {
    /** Registers a `Given` step. */
    public fun Given(expression: String, body: W.() -> Unit) {
        registry.add(expression) { world, _, _ -> world.body() }
    }

    /** Registers a `Given` step with one argument. */
    public fun <A> Given(expression: String, body: W.(A) -> Unit) {
        registry.add(expression) { world, args, _ -> world.body(cast(args, 0)) }
    }

    /** Registers a `Given` step with two arguments. */
    public fun <A, B> Given(expression: String, body: W.(A, B) -> Unit) {
        registry.add(expression) { world, args, _ -> world.body(cast(args, 0), cast(args, 1)) }
    }

    /** Registers a `Given` step that receives the step's doc string or data table. */
    public fun GivenWithContext(expression: String, body: W.(StepContext) -> Unit) {
        registry.add(expression) { world, _, argument -> world.body(StepContext(argument)) }
    }

    /** Registers a `When` step. */
    public fun When(expression: String, body: W.() -> Unit) {
        registry.add(expression) { world, _, _ -> world.body() }
    }

    /** Registers a `When` step with one argument. */
    public fun <A> When(expression: String, body: W.(A) -> Unit) {
        registry.add(expression) { world, args, _ -> world.body(cast(args, 0)) }
    }

    /** Registers a `When` step with two arguments. */
    public fun <A, B> When(expression: String, body: W.(A, B) -> Unit) {
        registry.add(expression) { world, args, _ -> world.body(cast(args, 0), cast(args, 1)) }
    }

    /** Registers a `When` step that receives the step's doc string or data table. */
    public fun WhenWithContext(expression: String, body: W.(StepContext) -> Unit) {
        registry.add(expression) { world, _, argument -> world.body(StepContext(argument)) }
    }

    /** Registers a `Then` step. */
    public fun Then(expression: String, body: W.() -> Unit) {
        registry.add(expression) { world, _, _ -> world.body() }
    }

    /** Registers a `Then` step with one argument. */
    public fun <A> Then(expression: String, body: W.(A) -> Unit) {
        registry.add(expression) { world, args, _ -> world.body(cast(args, 0)) }
    }

    /** Registers a `Then` step with two arguments. */
    public fun <A, B> Then(expression: String, body: W.(A, B) -> Unit) {
        registry.add(expression) { world, args, _ -> world.body(cast(args, 0), cast(args, 1)) }
    }

    /** Registers a `Then` step that receives the step's doc string or data table. */
    public fun ThenWithContext(expression: String, body: W.(StepContext) -> Unit) {
        registry.add(expression) { world, _, argument -> world.body(StepContext(argument)) }
    }

    /** Registers an `And` step. */
    public fun And(expression: String, body: W.() -> Unit) {
        registry.add(expression) { world, _, _ -> world.body() }
    }

    /** Registers an `And` step with one argument. */
    public fun <A> And(expression: String, body: W.(A) -> Unit) {
        registry.add(expression) { world, args, _ -> world.body(cast(args, 0)) }
    }

    /** Registers an `And` step with two arguments. */
    public fun <A, B> And(expression: String, body: W.(A, B) -> Unit) {
        registry.add(expression) { world, args, _ -> world.body(cast(args, 0), cast(args, 1)) }
    }

    /** Registers an `And` step that receives the step's doc string or data table. */
    public fun AndWithContext(expression: String, body: W.(StepContext) -> Unit) {
        registry.add(expression) { world, _, argument -> world.body(StepContext(argument)) }
    }

    /** Registers a `But` step. */
    public fun But(expression: String, body: W.() -> Unit) {
        registry.add(expression) { world, _, _ -> world.body() }
    }

    /** Registers a `But` step with one argument. */
    public fun <A> But(expression: String, body: W.(A) -> Unit) {
        registry.add(expression) { world, args, _ -> world.body(cast(args, 0)) }
    }

    /** Registers a `But` step with two arguments. */
    public fun <A, B> But(expression: String, body: W.(A, B) -> Unit) {
        registry.add(expression) { world, args, _ -> world.body(cast(args, 0), cast(args, 1)) }
    }

    /** Registers a `But` step that receives the step's doc string or data table. */
    public fun ButWithContext(expression: String, body: W.(StepContext) -> Unit) {
        registry.add(expression) { world, _, argument -> world.body(StepContext(argument)) }
    }

    /** Registers a parameter type usable from `{name}` in this scope. */
    public fun parameterType(name: String, regexp: String, transformer: (String) -> Any?) {
        registry.parameterType(name, regexp, transformer)
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> cast(args: List<Any?>, index: Int): T = args[index] as T
}

/**
 * Creates a [StepRegistry] and registers steps with the [StepsScope] DSL.
 *
 * ```kotlin
 * val authSteps = steps<AppWorld> {
 *     Given("I am on the login screen") { launchApp() }
 *     When("I sign in as {string} with password {string}") { email: String, password: String ->
 *         login.signIn(email, password)
 *     }
 * }
 * ```
 *
 * @param W the world type shared by every step.
 * @param block the registration block.
 * @return the populated registry. Call [StepRegistry.freeze] after all glue is registered.
 */
public fun <W : Any> steps(block: StepsScope<W>.() -> Unit): StepRegistry<W> {
    val registry = StepRegistry<W>()
    StepsScope(registry).block()
    return registry
}
