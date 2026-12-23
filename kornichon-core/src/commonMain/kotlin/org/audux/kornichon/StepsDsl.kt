package org.audux.kornichon

/**
 * A DSL scope for registering step definitions.
 *
 * Step expressions must be plain string literals at the call site so a future IDE plugin can index
 * them statically. The [Given], [When], [Then] and [And] helpers all register into the same
 * [StepRegistry]; the keyword is documentation only and does not affect matching.
 *
 * Step bodies receive the world as their receiver, so they can read and mutate it.
 *
 * @param W the world type shared by every step in this scope.
 */
public class StepsScope<W : Any>
internal constructor(
    internal val registry: StepRegistry<W>,
) {
    /** Registers a `Given` step. */
    public fun Given(expression: String, body: W.() -> Unit) {
        registry.add(expression) { world, _ -> world.body() }
    }

    /** Registers a `Given` step with one argument. */
    public fun <A> Given(expression: String, body: W.(A) -> Unit) {
        registry.add(expression) { world, args -> world.body(cast(args, 0)) }
    }

    /** Registers a `Given` step with two arguments. */
    public fun <A, B> Given(expression: String, body: W.(A, B) -> Unit) {
        registry.add(expression) { world, args -> world.body(cast(args, 0), cast(args, 1)) }
    }

    /** Registers a `When` step. */
    public fun When(expression: String, body: W.() -> Unit) {
        registry.add(expression) { world, _ -> world.body() }
    }

    /** Registers a `When` step with one argument. */
    public fun <A> When(expression: String, body: W.(A) -> Unit) {
        registry.add(expression) { world, args -> world.body(cast(args, 0)) }
    }

    /** Registers a `When` step with two arguments. */
    public fun <A, B> When(expression: String, body: W.(A, B) -> Unit) {
        registry.add(expression) { world, args -> world.body(cast(args, 0), cast(args, 1)) }
    }

    /** Registers a `Then` step. */
    public fun Then(expression: String, body: W.() -> Unit) {
        registry.add(expression) { world, _ -> world.body() }
    }

    /** Registers a `Then` step with one argument. */
    public fun <A> Then(expression: String, body: W.(A) -> Unit) {
        registry.add(expression) { world, args -> world.body(cast(args, 0)) }
    }

    /** Registers a `Then` step with two arguments. */
    public fun <A, B> Then(expression: String, body: W.(A, B) -> Unit) {
        registry.add(expression) { world, args -> world.body(cast(args, 0), cast(args, 1)) }
    }

    /** Registers an `And` step. */
    public fun And(expression: String, body: W.() -> Unit) {
        registry.add(expression) { world, _ -> world.body() }
    }

    /** Registers an `And` step with one argument. */
    public fun <A> And(expression: String, body: W.(A) -> Unit) {
        registry.add(expression) { world, args -> world.body(cast(args, 0)) }
    }

    /** Registers an `And` step with two arguments. */
    public fun <A, B> And(expression: String, body: W.(A, B) -> Unit) {
        registry.add(expression) { world, args -> world.body(cast(args, 0), cast(args, 1)) }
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
