package org.audux.kornichon

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.audux.kornichon.expressions.gherkin.DocString

class StepsDslTest {
    private class World {
        val calls = mutableListOf<String>()
    }

    @Test
    fun registersEveryKeywordAndArgumentOverload() {
        val registry =
            steps<World> {
                Given("given no args") { calls += "given" }
                Given("given one {int}") { value: Int -> calls += "given:$value" }
                Given("given two {int} {int}") { a: Int, b: Int -> calls += "given:$a,$b" }
                When("when no args") { calls += "when" }
                When("when one {int}") { value: Int -> calls += "when:$value" }
                When("when two {int} {int}") { a: Int, b: Int -> calls += "when:$a,$b" }
                Then("then no args") { calls += "then" }
                Then("then one {int}") { value: Int -> calls += "then:$value" }
                Then("then two {int} {int}") { a: Int, b: Int -> calls += "then:$a,$b" }
                And("and no args") { calls += "and" }
                And("and one {int}") { value: Int -> calls += "and:$value" }
                And("and two {int} {int}") { a: Int, b: Int -> calls += "and:$a,$b" }
                But("but no args") { calls += "but" }
                But("but one {int}") { value: Int -> calls += "but:$value" }
                But("but two {int} {int}") { a: Int, b: Int -> calls += "but:$a,$b" }
            }
        registry.freeze()
        val world = World()
        val inputs =
            listOf(
                "given no args",
                "given one 1",
                "given two 1 2",
                "when no args",
                "when one 3",
                "when two 3 4",
                "then no args",
                "then one 5",
                "then two 5 6",
                "and no args",
                "and one 7",
                "and two 7 8",
                "but no args",
                "but one 9",
                "but two 9 10",
            )
        inputs.forEach { text ->
            val match = requireNotNull(registry.find(text)) { "No step matched '$text'" }
            match.first.body(world, match.second, null)
        }
        assertEquals(
            listOf(
                "given",
                "given:1",
                "given:1,2",
                "when",
                "when:3",
                "when:3,4",
                "then",
                "then:5",
                "then:5,6",
                "and",
                "and:7",
                "and:7,8",
                "but",
                "but:9",
                "but:9,10",
            ),
            world.calls,
        )
    }

    @Test
    fun registersContextOverloadsForEveryKeyword() {
        val registry =
            steps<World> {
                GivenWithContext("given context") { context ->
                    calls += "given:${context.argument}"
                }
                WhenWithContext("when context") { context -> calls += "when:${context.argument}" }
                ThenWithContext("then context") { context -> calls += "then:${context.argument}" }
                AndWithContext("and context") { context -> calls += "and:${context.argument}" }
                ButWithContext("but context") { context -> calls += "but:${context.argument}" }
            }
        registry.freeze()
        val world = World()
        val argument = DocString("hello")
        listOf(
                "given context",
                "when context",
                "then context",
                "and context",
                "but context",
            )
            .forEach { text ->
                val match = requireNotNull(registry.find(text)) { "No step matched '$text'" }
                match.first.body(world, match.second, argument)
            }
        assertEquals(
            listOf(
                "given:DocString(content=hello, mediaType=null, line=0)",
                "when:DocString(content=hello, mediaType=null, line=0)",
                "then:DocString(content=hello, mediaType=null, line=0)",
                "and:DocString(content=hello, mediaType=null, line=0)",
                "but:DocString(content=hello, mediaType=null, line=0)",
            ),
            world.calls,
        )
    }

    @Test
    fun contextArgumentIsNullWhenStepHasNoArgument() {
        var seen: StepContext? = null
        val registry =
            steps<World> {
                GivenWithContext("no argument") { context -> seen = context }
            }
        registry.freeze()
        val match = requireNotNull(registry.find("no argument"))
        match.first.body(World(), match.second, null)
        assertNull(seen?.argument)
    }
}
