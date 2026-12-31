package org.audux.kornichon

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class StepRegistryTest {
    private class World {
        var count: Int = 0
    }

    @Test
    fun registersAndMatchesSteps() {
        val registry =
            steps<World> {
                Given("I have {int} items") { count: Int -> }
                When("I add {int}") { amount: Int -> }
            }
        registry.freeze()
        assertNotNull(registry.find("I have 3 items"))
        assertNotNull(registry.find("I add 2"))
        assertNull(registry.find("I remove 1"))
    }

    @Test
    fun resolvesParameterTypesAfterRegistration() {
        // The custom parameter type is registered after the step that uses it.
        val registry =
            steps<World> {
                Given("the value is {hex}") { value: Int -> }
                parameterType("hex", "[0-9a-f]+") { it.toInt(16) }
            }
        registry.freeze()
        val match = registry.find("the value is ff")
        assertNotNull(match)
        assertEquals(listOf(255), match.second)
    }

    @Test
    fun registrationOrderDoesNotMatter() {
        val first =
            steps<World> {
                Given("I have {int} items") { _: Int -> }
                parameterType("int", "-?\\d+") { it.toInt() }
            }
        val second =
            steps<World> {
                parameterType("int", "-?\\d+") { it.toInt() }
                Given("I have {int} items") { _: Int -> }
            }
        first.freeze()
        second.freeze()
        assertEquals(
            first.find("I have 5 items")?.second,
            second.find("I have 5 items")?.second,
        )
    }

    @Test
    fun findAllReportsOverlappingDefinitions() {
        val registry =
            steps<World> {
                Given("I have {int} items") { _: Int -> }
                Given("I have {word} items") { _: String -> }
            }
        registry.freeze()
        val matches = registry.findAll("I have 3 items")
        assertEquals(2, matches.size)
        assertEquals("I have {int} items", matches[0].first.expression)
        assertEquals("I have {word} items", matches[1].first.expression)
        // find() keeps first-match-wins semantics.
        assertEquals("I have {int} items", registry.find("I have 3 items")?.first?.expression)
    }

    @Test
    fun rejectsRegistrationAfterFreeze() {
        val registry = steps<World> { Given("I have {int} items") { _: Int -> } }
        registry.freeze()
        assertFailsWith<IllegalStateException> {
            registry.add("I add {int}") { _, _, _ -> }
        }
        assertFailsWith<IllegalStateException> {
            registry.parameterType("hex", "[0-9a-f]+") { it }
        }
    }

    @Test
    fun rejectsMatchingBeforeFreeze() {
        val registry = steps<World> { Given("I have {int} items") { _: Int -> } }
        assertFailsWith<IllegalStateException> { registry.find("I have 3 items") }
        assertFailsWith<IllegalStateException> { registry.findAll("I have 3 items") }
    }

    @Test
    fun freezeIsIdempotent() {
        val registry = steps<World> { Given("I have {int} items") { _: Int -> } }
        registry.freeze()
        registry.freeze()
        assertNotNull(registry.find("I have 3 items"))
    }

    @Test
    fun definitionsReturnsRegistrationOrder() {
        val registry =
            steps<World> {
                Given("I have {int} items") { _: Int -> }
                When("I add {int}") { _: Int -> }
            }
        assertEquals(
            listOf("I have {int} items", "I add {int}"),
            registry.definitions().map { it.expression },
        )
    }

    @Test
    fun parameterTypesReturnsRegisteredTypes() {
        val registry =
            steps<World> {
                parameterType("hex", "[0-9a-f]+") { it.toInt(16) }
            }
        assertEquals(setOf("hex"), registry.parameterTypes().keys)
    }
}
