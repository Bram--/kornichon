package org.audux.kornichon.expressions

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.audux.kornichon.expressions.gherkin.Step
import org.audux.kornichon.expressions.gherkin.StepKeyword

class SnippetAndSanitiserTest {
    @Test
    fun generatesSnippetForUndefinedSteps() {
        val snippet =
            SnippetGenerator.generate(
                listOf(
                    Step(StepKeyword.GIVEN, "I have 3 items", 1),
                    Step(StepKeyword.WHEN, "I add 2", 2),
                ),
            )
        assertTrue(snippet.contains("Given(\"I have {int} items\")"))
        assertTrue(snippet.contains("When(\"I add {int}\")"))
    }

    @Test
    fun generatesEmptySnippetForNoSteps() {
        assertEquals("", SnippetGenerator.generate(emptyList()))
    }

    @Test
    fun sanitisesScenarioNames() {
        assertEquals("Add one item", TestNameSanitiser.sanitise("Add one item"))
        assertEquals("Add 1 item", TestNameSanitiser.sanitise("Add 1 item!"))
        assertEquals("a b c", TestNameSanitiser.sanitise("a/b\\c"))
        assertEquals("unnamed scenario", TestNameSanitiser.sanitise("   "))
    }
}
